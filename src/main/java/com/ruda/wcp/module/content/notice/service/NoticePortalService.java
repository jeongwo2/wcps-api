/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticePortalService
 * 프로그램 목적: 사용자 공지 목록·요약·상세.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 내가 볼 수 있는 공지만 2) 열람 기록·조회수 하루 1회 3) 첨부·이전/다음
 * 코딩 순서 : list → summary → detail → files
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.notice.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.attachment.dto.AttachmentResponse;
import com.ruda.wcp.module.content.attachment.service.AttachmentService;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.request.NoticePortalSearchRequest;
import com.ruda.wcp.module.content.notice.dto.response.NoticePortalPageResponse;
import com.ruda.wcp.module.content.notice.dto.response.NoticePortalResponse;
import com.ruda.wcp.module.content.notice.dto.response.NoticeSummaryResponse;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;
import com.ruda.wcp.module.content.notice.mapper.NoticeMapper;
import com.ruda.wcp.module.content.notice.mapper.NoticePortalMapper;
import com.ruda.wcp.global.security.UserScope;
import com.ruda.wcp.global.security.UserScopeResolver;

import lombok.RequiredArgsConstructor;

@Service // 사용자 공지
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticePortalService {

    private final NoticePortalMapper portalMapper;
    private final NoticeMapper noticeMapper;             // 조회수 증가
    private final NoticeAdminMapper noticeAdminMapper;   // 열람 기록(관리자 열람률과 같은 데이터)
    private final AttachmentService attachmentService;
    private final UserScopeResolver userScopeResolver;

    /**
     * 메소드명 : list
     * 하는 일  : 공지 목록. separatePinned 이면 필독을 따로 담는다.
     * @param condition 검색 조건
     * @return 페이지 + 필독
     */
    public NoticePortalPageResponse list(NoticePortalSearchRequest condition) {
        UserScope scope = userScopeResolver.current();
        checkCondition(condition, scope);
        long total = portalMapper.countNotices(condition, scope);
        List<NoticePortalResponse> rows = total == 0 ? List.of()
                : portalMapper.selectNotices(condition, scope).stream().map(row -> base(row).build()).toList();
        List<NoticePortalResponse> pinned = condition.isSeparatePinned()
                ? portalMapper.selectPinned(condition, scope).stream().map(row -> base(row).build()).toList()
                : List.of();
        return NoticePortalPageResponse.of(rows, total, condition, pinned);
    }

    /** 탭별 건수와 내 소속 부서. */
    public NoticeSummaryResponse summary(NoticePortalSearchRequest condition) {
        UserScope scope = userScopeResolver.current();
        checkCondition(condition, scope);
        CamelHashMap counts = portalMapper.selectSummary(condition, scope);
        List<NoticeSummaryResponse.Dept> depts = portalMapper.selectDepts(scope).stream()
                .map(row -> new NoticeSummaryResponse.Dept(row.getLong("deptId"), row.getString("deptNm")))
                .toList();
        return new NoticeSummaryResponse(counts.getInt("allCnt", 0), counts.getInt("companyCnt", 0),
                counts.getInt("myDeptCnt", 0), counts.getInt("unreadCnt", 0), counts.getInt("pinnedUnreadCnt", 0), depts);
    }

    /**
     * 메소드명 : detail
     * 하는 일  : [3 단계] 상세 조회. 열람을 기록하고 조회수는 사람·날짜당 1번만 올린다.
     * @param noticeId  공지 ID
     * @param condition 목록 조건(이전/다음 계산용)
     * @return 본문·첨부·이전/다음
     * @throws BusinessException 볼 수 없는 공지(404)
     */
    @Transactional
    public NoticePortalResponse detail(Long noticeId, NoticePortalSearchRequest condition) {
        UserScope scope = userScopeResolver.current();
        checkCondition(condition, scope);
        CamelHashMap row = requireVisible(noticeId, scope);
        boolean firstRead = row.getLocalDateTime("firstReadAt") == null;
        boolean firstToday = portalMapper.countReadToday(noticeId, scope.userId()) == 0;
        noticeAdminMapper.upsertNoticeRead(noticeId, scope.loginId());
        if (firstToday) {
            noticeMapper.increaseNoticeViewCount(noticeId);
        }
        CamelHashMap saved = requireVisible(noticeId, scope); // 증가한 조회수·열람 시각을 다시 읽는다
        LocalDateTime firstReadAt = saved.getLocalDateTime("firstReadAt");
        return base(saved)
                .body(saved.getString("body"))
                .files(attachmentService.list(saved.getLong("fileGrpId")))
                .firstReadAt(firstReadAt)
                .firstReadNow(firstRead)
                .prevNotice(neighbor(noticeId, true, condition, scope))
                .nextNotice(neighbor(noticeId, false, condition, scope))
                .build();
    }

    /** ZIP 다운로드용 첨부 목록(볼 수 있는 공지만). */
    public List<AttachmentResponse> files(Long noticeId) {
        CamelHashMap row = requireVisible(noticeId, userScopeResolver.current());
        return attachmentService.list(row.getLong("fileGrpId"));
    }

    /** 첨부 다운로드 판정용. */
    public boolean isVisible(Long noticeId, UserScope scope) {
        return portalMapper.selectNotice(noticeId, scope).isPresent();
    }

    private CamelHashMap requireVisible(Long noticeId, UserScope scope) {
        // 숨김·예약·종료·대상 아님을 구분하지 않고 같은 404 (존재 여부 노출 금지)
        return portalMapper.selectNotice(noticeId, scope)
                .orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
    }

    /** 기간 역전과 남의 부서 조회를 거부한다. */
    private void checkCondition(NoticePortalSearchRequest condition, UserScope scope) {
        boolean periodReversed = condition.getFrom() != null && condition.getTo() != null
                && condition.getFrom().isAfter(condition.getTo());
        boolean otherDept = condition.getDeptId() != null && !scope.deptIds().contains(condition.getDeptId());
        if (periodReversed || otherDept) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    private NoticePortalResponse.Neighbor neighbor(Long noticeId, boolean older, NoticePortalSearchRequest condition,
            UserScope scope) {
        return portalMapper.selectNeighbor(noticeId, older, condition, scope)
                .map(row -> new NoticePortalResponse.Neighbor(row.getLong("noticeId"), row.getString("noticeTitle")))
                .orElse(null);
    }

    private NoticePortalResponse.NoticePortalResponseBuilder base(CamelHashMap row) {
        return NoticePortalResponse.builder()
                .noticeId(row.getLong("noticeId"))
                .category(row.getString("categoryNm"))
                .title(row.getString("noticeTitle"))
                .pinned(row.getString("pinnedYn"))
                .status(row.getString("noticeStatusCode"))
                .views(row.getInt("viewCnt", 0))
                .createdAt(row.getLocalDateTime("createdAt"))
                .publishFrom(row.getLocalDateTime("publishFrom"))
                .urgent(row.getString("urgentYn"))
                .scope(row.getString("scopeCode"))
                .postDeptName(row.getString("deptNm"))
                .newNotice("Y".equals(row.getString("newYn")))
                .read(row.getLocalDateTime("firstReadAt") != null)
                .fileCount(row.getInt("fileCnt", 0));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 열람. 데이터 흐름: 노출 판정 → 기록 → 응답. TODO:[개선안] 외부 링크 확인·본문 검색 인덱스(FULLTEXT).
 *
 * [초보자 핵심 개념]
 * 1) UPSERT : 없으면 INSERT, 있으면 UPDATE 를 한 문장으로.
 * 2) 빌더 : 목록과 상세가 공통 항목을 함께 쓴다.
 * ============================================================================
 */
