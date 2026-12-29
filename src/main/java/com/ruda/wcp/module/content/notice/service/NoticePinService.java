package com.ruda.wcp.module.content.notice.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminResponses;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

import static com.ruda.wcp.module.content.notice.NoticeCodes.HISTORY_TITLE_MAX;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_PUBLISHED;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticePinService
 * 프로그램 목적: 공지 상단 고정 순서 저장과 고정 한도 검사
 *  - 업무 설명: 고정은 게시된 공지만 가능하고 동시에 고정할 수 있는 수는 5건이다. 플랫폼 행을 잠가 한도 검사와 저장 사이에 다른 요청이 끼어들지 못하게 한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 고정 순서 저장  2) 고정 한도 검사(저장 서비스도 사용)
 * 코딩 순서 : ① 순서 중복 검사 ② 플랫폼 락 ③ 건별 조건부 UPDATE ④ 한도 재확인
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_NOTI_MGT)
 * 2026.12.22  WCPS    NoticeAdminService(626줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */

@Service // 업무 로직 Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 쓰기 메서드만 @Transactional
public class NoticePinService {

    private final NoticeAdminMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;

    // ================================================================== 고정 순서

    /**
     * 메소드명 : savePins
     * 하는 일  : 고정 목록의 순서·해제를 한 트랜잭션으로 저장한다. 한 건이라도 충돌·위반이면 전체 롤백한다.
     * @param req 고정 항목 목록(version 포함)
     * @return 처리 건수
     * @throws BusinessException COM_409, NTC_002, NTC_007, NTC_008
     * <pre>
     *  [사용처] NoticeAdminController.savePins
     *  [3 단계] 시스템 행 잠금으로 동시 고정 경쟁을 직렬화한 뒤 상한(5건)을 다시 센다.
     * </pre>
     */
    @Transactional
    public NoticeAdminResponses.CountResult savePins(NoticeAdminRequests.PinSave req) {
        String actor = administratorChecker.requireAdministrator();
        Set<Integer> orders = new HashSet<>();
        for (NoticeAdminRequests.PinItem item : req.items()) {
            if (YesNo.Y.equals(item.pinYn()) && (item.pinOrdr() == null || !orders.add(item.pinOrdr()))) {
                throw new BusinessException(NoticeErrorCode.PIN_INVALID); // 순서 누락·중복
            }
        }
        mapper.lockPlatform();
        for (NoticeAdminRequests.PinItem item : req.items()) {
            CamelHashMap cur = mapper.selectNoticeForUpdate(item.id()).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
            if (YesNo.Y.equals(item.pinYn()) && !ST_PUBLISHED.equals(cur.getString("statusCode"))) {
                throw new BusinessException(NoticeErrorCode.STATE_INVALID); // 게시된 공지만 고정
            }
            if (mapper.updateNoticePin(item.id(), item.pinYn(), YesNo.Y.equals(item.pinYn()) ? item.pinOrdr() : null, item.version(), actor) == 0) {
                throw new BusinessException(CommonErrorCode.CONFLICT);
            }
            historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTICE, String.valueOf(item.id()), StringUtils.truncate(cur.getString("title"), HISTORY_TITLE_MAX), item.id(), "PIN",
                    "pin=" + cur.getString("pinYn") + "/" + cur.getString("pinOrdr"), "pin=" + item.pinYn() + "/" + item.pinOrdr(), null);
        }
        if (mapper.countOverlapPinned(null, DateTimeUtils.now(), null) > NoticeAdminRequests.PIN_MAX) {
            throw new BusinessException(NoticeErrorCode.PIN_LIMIT);
        }
        return new NoticeAdminResponses.CountResult(req.items().size());
    }

    /** 고정 상한: 시스템 행을 잠근 뒤 기간이 겹치는 고정 공지가 이미 5건이면 거부한다. */
    @Transactional // 바깥(저장) 트랜잭션에 참여해 플랫폼 락과 한도 검사를 같은 트랜잭션에서 수행
    public void checkPinLimit(Long selfId, LocalDateTime from, LocalDateTime end) {
        mapper.lockPlatform();
        if (mapper.countOverlapPinned(selfId, from, end) >= NoticeAdminRequests.PIN_MAX) {
            throw new BusinessException(NoticeErrorCode.PIN_LIMIT);
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 고정 순서 일괄 저장과 고정 한도 검사.
 * - 데이터 흐름: 요청 → 관리자 확인 → 순서 검증 → 플랫폼 락 → 행 잠금·조건부 UPDATE·이력 → 한도 재확인
 * - 개선점: TODO:[개선안] 상태 문자열·액션 문자열을 enum 으로 전환(후속 단계).
 * [초보자 핵심 개념]
 * 1) 행 잠금(FOR UPDATE): 검사와 변경 사이에 다른 사용자가 끼어들지 못하게 한다.
 * 2) 낙관적 잠금: version(updated_at) 이 다르면 0건 갱신으로 충돌을 알린다.
 * ============================================================================
 */
