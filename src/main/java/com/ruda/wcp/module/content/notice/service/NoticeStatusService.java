package com.ruda.wcp.module.content.notice.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.content.notice.NoticeErrorCode;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests.IdVersion;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminResponses;
import com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

import static com.ruda.wcp.module.content.notice.NoticeCodes.HISTORY_TITLE_MAX;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_DELETED;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_DRAFT;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_HIDDEN;
import static com.ruda.wcp.module.content.notice.NoticeCodes.ST_PUBLISHED;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.service.NoticeStatusService
 * 프로그램 목적: 공지 상태 일괄 조치(종료·숨김·삭제·복원)
 *  - 업무 설명: 상태 전이 표에 따라 건별 트랜잭션으로 처리한다. 한 건이 실패해도 다른 건은 반영하는 부분 성공이며 낙관적 잠금은 updated_at 이다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 상태 전이 표  2) 건별 부분 성공  3) 이력 기록
 * 코딩 순서 : ① 사유 검증 ② 건별 실행 ③ 상태 전이 적용
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_NOTI_MGT)
 * 2026.12.22  WCPS    NoticeAdminService(626줄)를 책임별로 분리 — 동작·API 변경 없음
 * ============================================================================
 */

@Service // 업무 로직 Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 쓰기 메서드만 @Transactional
public class NoticeStatusService {

    private static final String RESULT_SUCCESS = "SUCCESS";
    private static final String RESULT_FAIL = "FAIL";

    private final NoticeAdminMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final TransactionTemplate transactionTemplate;

    // ================================================================== 상태 일괄 조치

    /**
     * 메소드명 : changeStatus
     * 하는 일  : 게시종료(END)·숨김(HIDE)·삭제(DELETE)·복구(RESTORE)를 건별 트랜잭션으로 처리한다(부분 성공).
     * @param req 조치 요청
     * @return 건별 결과(성공·실패 건수)
     * @throws BusinessException NTC_011 사유 누락(숨김·삭제)
     * <pre>
     *  [사용처] NoticeAdminController.changeStatus
     *  [3 단계] 건별 트랜잭션: 실패 건만 롤백하고 나머지는 반영한다. 충돌·상태 오류는 건별 결과 코드로 돌려준다.
     * </pre>
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // 바깥 트랜잭션 없이 건별 트랜잭션(실패 건만 롤백)
    public NoticeAdminResponses.BulkResult changeStatus(NoticeAdminRequests.StatusChange req) {
        String actor = administratorChecker.requireAdministrator();
        String reason = reasonOf(req.reason(), "HIDE".equals(req.action()) || "DELETE".equals(req.action()));
        List<NoticeAdminResponses.BulkItem> results = new ArrayList<>();
        for (IdVersion item : req.items()) {
            results.add(runOne(item, () -> transactionTemplate.execute(s -> applyStatus(actor, item, req.action(), reason))));
        }
        int success = (int) results.stream().filter(r -> RESULT_SUCCESS.equals(r.result())).count();
        return new NoticeAdminResponses.BulkResult(success, results.size() - success, results);
    }

    /** 조치 1건(건별 트랜잭션 안). 전이 표를 벗어나면 NTC_002, version 불일치면 COM_409. */
    /** 조치 1건(건별 트랜잭션 안). 전이 표를 벗어나면 NTC_002, version 불일치면 COM_409. */
    private LocalDateTime applyStatus(String actor, IdVersion item, String action, String reason) {
        CamelHashMap cur = mapper.selectNoticeForUpdate(item.id()).orElseThrow(() -> new BusinessException(NoticeErrorCode.NOTICE_NOT_FOUND));
        String status = cur.getString("statusCode");
        Transition to = transitionOf(action, cur, DateTimeUtils.now());
        if (mapper.updateNoticeStatus(item.id(), to.next(), to.prev(), reason, to.publishTo(), to.clearPin(), item.version(), actor) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_NOTICE, String.valueOf(item.id()), StringUtils.truncate(cur.getString("title"), HISTORY_TITLE_MAX), item.id(), action,
                "status=" + status, "status=" + to.next(), reason);
        return mapper.selectNoticeForUpdate(item.id()).map(r -> r.getLocalDateTime("version")).orElse(null);
    }

    /** 상태 전이 결과: 다음 상태, 복원용 직전 상태, 게시 종료일시, 상단 고정 해제 여부. */
    private record Transition(String next, String prev, LocalDateTime publishTo, boolean clearPin) {
    }

    /** 조치별 전이 규칙. 허용되지 않는 상태면 예외. */
    private Transition transitionOf(String action, CamelHashMap cur, LocalDateTime now) {
        String status = cur.getString("statusCode");
        return switch (action) {
            case "END" -> { // 게시중·예약만. 예약은 게시 전 취소(임시로), 게시중은 종료일시를 지금으로
                requireStatus(ST_PUBLISHED.equals(status));
                LocalDateTime publishFrom = cur.getLocalDateTime("publishFrom");
                boolean scheduled = publishFrom != null && publishFrom.isAfter(now);
                yield new Transition(scheduled ? ST_DRAFT : ST_PUBLISHED, null, scheduled ? null : now, true);
            }
            case "HIDE" -> {
                requireStatus(ST_PUBLISHED.equals(status));
                yield new Transition(ST_HIDDEN, status, null, true);
            }
            case "DELETE" -> {
                requireStatus(!ST_DELETED.equals(status));
                yield new Transition(ST_DELETED, status, null, true);
            }
            case "RESTORE" -> { // 숨김·삭제만. 직전 상태로 복원(없으면 임시)
                requireStatus(ST_HIDDEN.equals(status) || ST_DELETED.equals(status));
                String before = cur.getString("prevStatusCode");
                boolean restorable = ST_PUBLISHED.equals(before) || ST_DRAFT.equals(before);
                yield new Transition(restorable ? before : ST_DRAFT, null, null, false);
            }
            default -> throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        };
    }

    private static void requireStatus(boolean allowed) {
        if (!allowed) {
            throw new BusinessException(NoticeErrorCode.STATE_INVALID);
        }
    }

    /** 건별 실행 결과를 성공·실패 항목으로 바꾼다. 업무 오류는 코드·메시지만 담는다(스택·SQL 미포함). */
    private NoticeAdminResponses.BulkItem runOne(IdVersion item, Supplier<LocalDateTime> task) {
        try {
            return new NoticeAdminResponses.BulkItem(item.id(), RESULT_SUCCESS, null, null, task.get());
        } catch (BusinessException e) {
            return new NoticeAdminResponses.BulkItem(item.id(), RESULT_FAIL, e.getErrorCode().getCode(), e.getErrorCode().getMessage(), null);
        }
    }

    /** 사유 정책: 필수면 5~200자, 아니면 공백은 NULL 로 정리. */
    private static String reasonOf(String reason, boolean required) {
        String text = reason == null ? "" : reason.trim();
        if (required && (text.length() < NoticeAdminRequests.REASON_MIN || text.length() > NoticeAdminRequests.REASON_MAX)) {
            throw new BusinessException(NoticeErrorCode.REASON_REQUIRED);
        }
        return text.isEmpty() ? null : text;
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 상태 일괄 조치. 허용 전이만 통과시키고 실패 건은 코드·메시지로 응답한다.
 * - 데이터 흐름: 요청 → 관리자 확인 → 사유 검증 → (건별 트랜잭션: 행 잠금 → 전이 → 조건부 UPDATE → 이력) → 결과 집계
 * - 개선점: TODO:[개선안] 상태 문자열·액션 문자열을 enum 으로 전환(후속 단계).
 * [초보자 핵심 개념]
 * 1) 부분 성공: 건별 TransactionTemplate 으로 실패 건만 롤백한다.
 * 2) NOT_SUPPORTED: 바깥 트랜잭션 없이 시작해 건별 트랜잭션이 서로 영향을 주지 않게 한다.
 * ============================================================================
 */
