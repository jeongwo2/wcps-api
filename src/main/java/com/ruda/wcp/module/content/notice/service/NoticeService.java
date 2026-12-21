package com.ruda.wcp.module.content.notice.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.request.NoticeSaveRequest;
import com.ruda.wcp.module.content.notice.dto.request.NoticeSearchRequest;
import com.ruda.wcp.module.content.notice.dto.request.NoticeStatusRequest;
import com.ruda.wcp.module.content.notice.dto.response.NoticeResponse;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;
import com.ruda.wcp.module.content.notice.mapper.NoticeMapper;
import com.ruda.wcp.module.content.notice.model.Notice;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.auth.CurrentUserProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticeService
 * 프로그램 목적: 공지 관리 조회·등록·수정·게시 상태 변경·삭제, 사용자용 게시 공지 조회
 *  - 업무 설명: 관리(등록·수정·삭제·전체 조회)는 최고관리자만 접근한다. 사용자용 조회는 로그인한 사용자라면 게시 중인 공지만 볼 수 있다.
 *    공지 본문은 텍스트로만 취급하며 화면은 textContent 로 출력한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * 2026.11.18  WCPS    사용자용 게시 공지 목록·상세 조회 추가(로그인 사용자, 게시 중인 공지만, 상세 조회 시 조회수 증가)
 * 2026.12.15  WCPS    상세 조회 시 열람 기록(tb_notice_read) 저장, 예약·종료 공지는 사용자 조회에서 제외
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NoticeService {

    private final NoticeMapper noticeMapper;
    private final NoticeAdminMapper noticeAdminMapper;
    private static final String PUBLISHED = "PUBLISHED";

    private final AdministratorChecker administratorChecker;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 메소드명 : getNotices
     * 하는 일  : 관리자 화면용 공지 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403 관리자 아님
     * <pre>
     *  [사용처] NoticeController.getNotices
     * </pre>
     */
    public PageResponse<NoticeResponse> getNotices(NoticeSearchRequest condition) {
        administratorChecker.requireAdministrator();
        return getNoticePage(condition);
    }

    /**
     * 메소드명 : createNotice
     * 하는 일  : 공지를 등록한다. 작성자 등 감사 컬럼은 서버가 채운다.
     * @param request 공지 등록 요청
     * @return 등록된 공지
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] NoticeController.createNotice
     * </pre>
     */
    @Transactional
    public NoticeResponse createNotice(NoticeSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        Notice notice = request.toModel(null);
        notice.markCreatedBy(loginId);
        noticeMapper.insertNotice(notice);
        log.info("[공지] 등록 완료: noticeId={}", notice.getNoticeId());
        return NoticeResponse.from(findNotice(notice.getNoticeId()));
    }

    /**
     * 메소드명 : updateNotice
     * 하는 일  : 공지를 수정한다. 조회수는 수정 대상이 아니라 그대로 유지한다.
     * @param noticeId 공지 PK
     * @param request 공지 수정 요청
     * @return 수정된 공지
     * @throws BusinessException NOTICE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] NoticeController.updateNotice
     * </pre>
     */
    @Transactional
    public NoticeResponse updateNotice(Long noticeId, NoticeSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findNotice(noticeId);
        Notice notice = request.toModel(noticeId);
        notice.markUpdatedBy(loginId);
        noticeMapper.updateNotice(notice); // 조회수는 수정하지 않는다
        log.info("[공지] 수정 완료: noticeId={}", noticeId);
        return NoticeResponse.from(findNotice(noticeId));
    }

    /**
     * 메소드명 : updateStatus
     * 하는 일  : 공지 게시 상태(게시·숨김)만 바꾼다.
     * @param noticeId 공지 PK
     * @param request 상태 변경 요청
     * @throws BusinessException NOTICE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] NoticeController.updateStatus
     * </pre>
     */
    @Transactional
    public void updateStatus(Long noticeId, NoticeStatusRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (noticeMapper.updateNoticeStatus(noticeId, request.getStatusCode(), loginId) == 0) {
            throw new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND);
        }
        log.info("[공지] 상태 변경 완료: noticeId={}, status={}", noticeId, request.getStatusCode());
    }

    /**
     * 메소드명 : deleteNotice
     * 하는 일  : 공지를 삭제한다. 삭제된 행이 없으면 대상이 없는 것으로 본다.
     * @param noticeId 공지 PK
     * @throws BusinessException NOTICE_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] NoticeController.deleteNotice
     * </pre>
     */
    @Transactional
    public void deleteNotice(Long noticeId) {
        administratorChecker.requireAdministrator();
        if (noticeMapper.deleteNotice(noticeId) == 0) {
            throw new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND);
        }
        log.info("[공지] 삭제 완료: noticeId={}", noticeId);
    }

    /**
     * 메소드명: getPublishedNotices
     * 하는 일: 사용자용 공지 목록. 로그인한 사용자라면 누구나 볼 수 있고, 게시 중인 공지만 상단 고정 우선·최신순으로 돌려준다.
     * @param condition 검색 조건(제목·분류, 페이징). 게시 상태는 요청 값과 무관하게 PUBLISHED 로 고정한다
     * @return 게시 중인 공지 페이지
     * @throws BusinessException COM_401 로그인하지 않은 경우
     */
    public PageResponse<NoticeResponse> getPublishedNotices(NoticeSearchRequest condition) {
        currentUserProvider.getLoginId();
        return getNoticePage(publishedSearchCondition(condition));
    }

    /** 요청 객체는 그대로 두고 사용자 조회에만 게시 상태를 강제한다. */
    private NoticeSearchRequest publishedSearchCondition(NoticeSearchRequest condition) {
        NoticeSearchRequest published = new NoticeSearchRequest();
        published.setPage(condition.getPage());
        published.setSize(condition.getSize());
        published.setTitle(condition.getTitle());
        published.setCategory(condition.getCategory());
        published.setStatusCode(PUBLISHED);
        return published;
    }

    /**
     * 메소드명: getPublishedNotice
     * 하는 일: 사용자용 공지 상세. 게시 중인 공지만 조회되고 조회수가 1 올라간다. 게시 중이 아니면 없는 공지처럼 응답한다.
     * @param noticeId 공지 ID
     * @return 공지 1건
     * @throws BusinessException NTC_001 없거나 게시 중이 아닌 공지, COM_401 로그인하지 않은 경우
     */
    @Transactional
    public NoticeResponse getPublishedNotice(Long noticeId) {
        String loginId = currentUserProvider.getLoginId();
        if (noticeMapper.increaseNoticeViewCount(noticeId) == 0) {
            throw new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND); // 숨김·예약·종료 공지의 존재 여부를 알리지 않는다
        }
        noticeAdminMapper.upsertNoticeRead(noticeId, loginId); // [변경 2026.12.15] 열람 기록(첫 열람 유지, 횟수 증가) - 관리자 열람 현황용
        return NoticeResponse.from(findNotice(noticeId));
    }

    /**
     * 메소드명 : getNoticePage
     * 하는 일  : 공지 목록 공통 조회. 건수가 0 이면 목록 조회 쿼리를 생략한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * <pre>
     *  [사용처] getNotices
     * </pre>
     */
    private PageResponse<NoticeResponse> getNoticePage(NoticeSearchRequest condition) {
        long totalCount = noticeMapper.countNoticeList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<NoticeResponse> content = noticeMapper.selectNoticeList(condition).stream().map(NoticeResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : findNotice
     * 하는 일  : 공지 1건을 조회하고 없으면 예외를 던진다.
     * @param noticeId 공지 PK
     * @return 공지
     * @throws BusinessException NOTICE_NOT_FOUND
     * <pre>
     *  [사용처] create·update 후 응답 조립
     * </pre>
     */
    private Notice findNotice(Long noticeId) {
        return noticeMapper.selectNotice(noticeId).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰] 공지 서비스. 데이터 흐름: 관리 API 는 관리자 확인 후 처리, 사용자 API 는 로그인만 확인하고 게시 중인 공지만 반환.
 * - 숨김 공지를 요청 파라미터로 조회하지 못하게 상태(PUBLISHED)를 서버에서 고정한다. 게시 중이 아니면 없는 공지처럼 404.
 * - 보안 관련: 존재 여부 비노출(IDOR 대응) → ZAP 점검 대상.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 서버에서 조건 고정: 화면이 보낸 상태 값을 믿지 않고 서버가 PUBLISHED 로 덮어쓴다.
 * 2) 존재 여부 숨기기: 권한이 없는 대상은 "없음"과 같은 응답을 줘 정보 노출을 막는다.
 * ============================================================================
 */
