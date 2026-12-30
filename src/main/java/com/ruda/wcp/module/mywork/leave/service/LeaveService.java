package com.ruda.wcp.module.mywork.leave.service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.Year;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.mywork.leave.LeaveRequestErrorCode;
import com.ruda.wcp.module.mywork.leave.dto.request.LeaveCreateRequest;
import com.ruda.wcp.module.mywork.leave.dto.response.LeaveCalcResponse;
import com.ruda.wcp.module.mywork.leave.dto.request.LeaveDecisionRequest;
import com.ruda.wcp.module.mywork.leave.dto.response.LeaveBalanceResponse;
import com.ruda.wcp.module.mywork.leave.dto.response.LeaveRequestResponse;
import com.ruda.wcp.module.mywork.leave.mapper.LeaveMapper;
import com.ruda.wcp.module.mywork.leave.model.LeaveRequest;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.security.UserIdResolver;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.leave.service.LeaveService
 * 프로그램 목적: 일반사용자의 연차·반차 신청, 잔여일 확인, 신청 현황 조회·취소를 처리하고 관리자가 승인·반려한다.
 *  - 업무 설명: 신청 일수는 서버가 계산한다(주말·공휴일 제외, 반차 0.5일). 잔여 = 부여 - 사용(승인) - 승인 대기 중인 신청.
 *               승인하면 사용 일수가 늘고, 승인된 휴가를 시작 전에 취소하면 사용 일수를 되돌린다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 잔여일 조회  2) 신청(검증·차감 일수 계산)  3) 내 신청 현황·취소  4) 관리자 승인·반려
 * 코딩 순서 : ① 로그인 사용자 → ② 입력 검증·일수 계산 → ③ 잔여 행 잠금 → ④ 잔여·중복 검사 → ⑤ 저장
 *  - 책임      : 휴가 업무 규칙 (SQL 은 LeaveMapper)
 *  - 허용 의존 : global, module.mywork.leave 내부
 *  - 변경 영향 : /api/portal/leaves, tb_leave_request, tb_leave_balance
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 휴가 업무 서비스
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class LeaveService {

    /** 연초에 처음 조회·신청할 때 자동으로 부여하는 기본 연차 일수. */
    private static final BigDecimal DEFAULT_ANNUAL_DAYS = new BigDecimal("15.0");
    private static final BigDecimal HALF_DAY = new BigDecimal("0.5");
    /** 한 번에 신청할 수 있는 최대 기간(일). 일수 계산 반복 횟수를 제한한다. */
    private static final int MAX_PERIOD_DAYS = 60;

    private static final String TYPE_ANNUAL = "ANNUAL";
    private static final String STATUS_REQUESTED = "REQUESTED";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String DECISION_APPROVE = "APPROVE";

    private final LeaveMapper mapper;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)
    private final CurrentUserProvider currentUserProvider;
    private final AdministratorChecker administratorChecker;

    // ------------------------------------------------------------------------
    // [조회] 잔여일 · 내 신청 현황 · 처리 대기 목록
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : getBalance
     * 하는 일  : 해당 연도의 내 연차 현황(부여·사용·승인 대기·잔여)을 반환한다. 행이 없으면 기본 연차로 만든다.
     * <pre>[사용처] LeaveController.balance</pre>
     */
    @Transactional // 처음 조회 시 연차 행을 만들 수 있어 쓰기 트랜잭션이 필요하다
    public LeaveBalanceResponse getBalance(int year) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        CamelHashMap balance = ensureBalance(userId, year, loginId);
        return toBalance(userId, year, balance);
    }

    /**
     * 메소드명 : calc
     * 하는 일  : 신청 전 미리보기. 신청과 같은 규칙으로 기간을 검증하고 차감 일수·신청 전후 잔여·기간 중복을 계산한다. 아무것도 저장하지 않는다.
     * @throws BusinessException LRQ_001 기간 오류
     * <pre>[사용처] LeaveController.calc</pre>
     */
    @Transactional(readOnly = true)
    public LeaveCalcResponse calc(String type, LocalDate startDate, LocalDate endDate) {
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        LeaveCreateRequest request = new LeaveCreateRequest(type, startDate, endDate, null);
        validatePeriod(request);
        BigDecimal days = calculateDays(request);
        int year = startDate.getYear();
        CamelHashMap balance = mapper.findBalance(userId, year); // 행이 없으면 기본 부여일로 본다(조회만, 생성하지 않음)
        BigDecimal pending = mapper.sumRequestedDays(userId, firstDay(year), lastDay(year));
        BigDecimal before = balance == null ? DEFAULT_ANNUAL_DAYS.subtract(pending) : remaining(balance, pending);
        BigDecimal after = before.subtract(days);
        boolean overlapped = mapper.countOverlap(userId, startDate, endDate) > 0;
        return new LeaveCalcResponse(type, startDate, endDate, days, before, after, after.signum() >= 0 && !overlapped, overlapped);
    }

    /**
     * 메소드명 : listMine
     * 하는 일  : 해당 연도(시작일 기준)의 내 휴가 신청 목록. 최근 신청 순.
     * <pre>[사용처] LeaveController.listMine</pre>
     */
    public List<LeaveRequestResponse> listMine(int year) {
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        return mapper.listMine(userId, firstDay(year), lastDay(year)).stream().map(LeaveRequestResponse::from).toList();
    }

    /** 본인 휴가 신청의 저장된 상세를 조회한다. */
    public LeaveRequestResponse detailMine(Long leaveReqId) {
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        LeaveRequest item = mapper.findMine(userId, leaveReqId);
        if (item == null) throw new BusinessException(LeaveRequestErrorCode.REQUEST_NOT_FOUND);
        return LeaveRequestResponse.from(item);
    }

    /**
     * 메소드명 : listPending
     * 하는 일  : 처리 대기(REQUESTED) 신청 목록. 관리자만 조회한다.
     * @throws BusinessException COM_403 관리자 아님
     * <pre>[사용처] LeaveController.pending</pre>
     */
    public List<LeaveRequestResponse> listPending() {
        administratorChecker.requireAdministrator();
        return mapper.listPending().stream().map(LeaveRequestResponse::from).toList();
    }

    // ------------------------------------------------------------------------
    // [변경] 신청 · 취소 · 관리자 처리
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : create
     * 하는 일  : 연차·반차를 신청한다. 일수를 계산하고 잔여일·기간 중복을 확인한 뒤 REQUESTED 로 등록한다.
     * @throws BusinessException LRQ_001 기간 오류, LRQ_002 잔여 부족, LRQ_003 기간 중복
     * <pre>[사용처] LeaveController.create</pre>
     */
    @Transactional
    public LeaveRequestResponse create(LeaveCreateRequest request) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        validatePeriod(request);
        BigDecimal days = calculateDays(request);

        // [1 단계] 같은 사용자의 동시 신청이 잔여일을 넘기지 않도록 연차 행을 잠근다
        int year = request.startDate().getYear();
        ensureBalance(userId, year, loginId);
        CamelHashMap balance = mapper.lockBalance(userId, year);

        // [2 단계] 잔여일·기간 중복 검사
        BigDecimal remaining = remaining(balance, mapper.sumRequestedDays(userId, firstDay(year), lastDay(year)));
        if (remaining.compareTo(days) < 0) {
            throw new BusinessException(LeaveRequestErrorCode.INSUFFICIENT_BALANCE);
        }
        if (mapper.countOverlap(userId, request.startDate(), request.endDate()) > 0) {
            throw new BusinessException(LeaveRequestErrorCode.PERIOD_OVERLAPPED);
        }

        // [3 단계] 등록. 신청자·일수·상태는 서버가 정한다 (요청으로 받지 않는다)
        LeaveRequest item = new LeaveRequest();
        item.setUserId(userId);
        item.setLeaveTypeCode(request.type());
        item.setStartDate(request.startDate());
        item.setEndDate(request.endDate());
        item.setLeaveDays(days);
        item.setReason(request.reason() == null || request.reason().isBlank() ? null : request.reason().trim());
        item.markCreatedBy(loginId);
        mapper.insertRequest(item);
        log.info("[연차] 신청 완료: leaveReqId={}, type={}, days={}", item.getLeaveReqId(), request.type(), days);
        item.setStatusCode(STATUS_REQUESTED);
        return LeaveRequestResponse.from(item);
    }

    /**
     * 메소드명 : cancel
     * 하는 일  : 본인 신청을 취소한다. 처리 전 신청과 시작 전 승인 건만 가능하며, 승인 건은 사용 일수를 되돌린다.
     * @throws BusinessException LRQ_004 신청 없음(남의 신청 포함), LRQ_005 취소 불가 상태
     * <pre>[사용처] LeaveController.cancel</pre>
     */
    @Transactional
    public void cancel(Long leaveReqId) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        LeaveRequest current = mapper.lockRequest(leaveReqId);
        if (current == null || !userId.equals(current.getUserId())) {
            throw new BusinessException(LeaveRequestErrorCode.REQUEST_NOT_FOUND); // 남의 신청은 존재 여부를 알리지 않는다
        }
        boolean wasApproved = STATUS_APPROVED.equals(current.getStatusCode());
        if (mapper.cancel(leaveReqId, userId, DateTimeUtils.today(), loginId) == 0) {
            throw new BusinessException(LeaveRequestErrorCode.NOT_CANCELABLE);
        }
        log.info("[연차] 신청 취소 완료: leaveReqId={}, 승인건 취소={}", leaveReqId, wasApproved);
        if (wasApproved) {
            mapper.decreaseUsedDays(userId, current.getStartDate().getYear(), current.getLeaveDays(), loginId);
        }
    }

    /**
     * 메소드명 : createForApproval
     * 하는 일  : 전자결재 상신과 같은 트랜잭션에서 휴가 신청을 만들고 결재 문서를 연결한다(검증 실패 시 상신도 롤백).
     * @param aprvDocId 결재 문서 PK
     * @return 휴가 신청 PK
     * <pre>[사용처] LeaveApprovalListener (ApprovalSubmitEvent)</pre>
     */
    @Transactional
    public Long createForApproval(Long aprvDocId, LeaveCreateRequest request) {
        LeaveRequestResponse created = create(request);
        mapper.linkApproval(created.id(), aprvDocId);
        return created.id();
    }

    /**
     * 메소드명 : cancelByApproval
     * 하는 일  : 결재 문서가 회수되면 연결된 휴가 신청(처리 전)을 취소한다. 이미 처리됐거나 없으면 건너뛴다.
     * <pre>[사용처] LeaveApprovalListener (ApprovalWithdrawnEvent)</pre>
     */
    @Transactional
    public void cancelByApproval(Long leaveReqId) {
        LeaveRequest current = mapper.lockRequest(leaveReqId);
        if (current == null || !STATUS_REQUESTED.equals(current.getStatusCode())) {
            return;
        }
        mapper.cancel(leaveReqId, current.getUserId(), DateTimeUtils.today(), currentUserProvider.getLoginId());
    }

    /**
     * 메소드명 : decide
     * 하는 일  : 관리자가 처리 대기 신청을 승인·반려한다. 승인하면 사용 일수를 늘리고, 반려는 사유가 필요하다.
     * @throws BusinessException LRQ_004 신청 없음, LRQ_006 처리 불가 상태, LRQ_002 잔여 부족, LRQ_007 반려 사유 없음
     * <pre>[사용처] LeaveController.decide</pre>
     */
    @Transactional
    public void decide(Long leaveReqId, LeaveDecisionRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        LeaveRequest current = mapper.lockRequest(leaveReqId);
        if (current == null) {
            throw new BusinessException(LeaveRequestErrorCode.REQUEST_NOT_FOUND);
        }
        if (!STATUS_REQUESTED.equals(current.getStatusCode())) {
            throw new BusinessException(LeaveRequestErrorCode.NOT_DECIDABLE);
        }
        boolean approve = DECISION_APPROVE.equals(request.decision());
        String comment = request.comment() == null ? null : request.comment().trim();
        if (!approve && (comment == null || comment.isEmpty())) {
            throw new BusinessException(LeaveRequestErrorCode.REJECT_COMMENT_REQUIRED);
        }
        applyDecision(current, leaveReqId, approve, comment, loginId);
    }

    /**
     * 메소드명 : applyApprovalResult
     * 하는 일  : 전자결재가 최종 승인·반려로 끝났을 때 연결된 휴가 신청의 상태를 동기화한다(승인이면 사용 일수 반영).
     *            신청이 없거나 이미 처리·취소된 경우에는 결재 자체를 막지 않도록 건너뛰고 경고만 남긴다.
     * @param leaveReqId 휴가 신청 PK (결재 문서의 resourceId)
     * @param approved   true 최종 승인, false 반려
     * @param comment    결재 의견(반려 사유)
     * @throws BusinessException LRQ_002 승인인데 잔여 연차 부족(이 경우 결재 승인도 함께 롤백된다)
     * <pre>[사용처] LeaveApprovalListener (ApprovalCompletedEvent)</pre>
     */
    @Transactional
    public void applyApprovalResult(Long leaveReqId, boolean approved, String comment) {
        String loginId = currentUserProvider.getLoginId(); // 마지막 결재자
        LeaveRequest current = mapper.lockRequest(leaveReqId);
        if (current == null || !STATUS_REQUESTED.equals(current.getStatusCode())) {
            log.warn("[연차] 결재 결과 동기화 건너뜀(신청 없음 또는 처리 불가 상태): leaveReqId={}", leaveReqId);
            return;
        }
        applyDecision(current, leaveReqId, approved, comment == null || comment.isBlank() ? null : comment.trim(), loginId);
    }

    /** 승인이면 사용 일수를 늘리고 신청 상태를 승인·반려로 바꾼다. decide(관리자 직접 처리)와 applyApprovalResult(결재 연동)가 공유한다. */
    private void applyDecision(LeaveRequest current, Long leaveReqId, boolean approve, String comment, String loginId) {
        if (approve) {
            int year = current.getStartDate().getYear();
            ensureBalance(current.getUserId(), year, loginId);
            mapper.lockBalance(current.getUserId(), year);
            // 부여 일수를 넘으면 영향 행 0 → 잔여 부족
            if (mapper.increaseUsedDays(current.getUserId(), year, current.getLeaveDays(), loginId) == 0) {
                throw new BusinessException(LeaveRequestErrorCode.INSUFFICIENT_BALANCE);
            }
        }
        if (mapper.decide(leaveReqId, approve ? STATUS_APPROVED : STATUS_REJECTED, comment, loginId) == 0) {
            throw new BusinessException(LeaveRequestErrorCode.NOT_DECIDABLE);
        }
        log.info("[연차] 승인·반려 처리 완료: leaveReqId={}, approve={}", leaveReqId, approve);
    }

    // ------------------------------------------------------------------------
    // [내부] 검증 · 일수 계산 · 연차 행 보장
    // ------------------------------------------------------------------------

    /** 기간 검증: 오늘 이후, 시작≤종료, 같은 연도, 최대 60일, 반차는 하루만. */
    private void validatePeriod(LeaveCreateRequest request) {
        LocalDate start = request.startDate();
        LocalDate end = request.endDate();
        boolean half = !TYPE_ANNUAL.equals(request.type());
        boolean invalid = end.isBefore(start)
                || start.isBefore(DateTimeUtils.today())
                || start.getYear() != end.getYear()
                || start.plusDays(MAX_PERIOD_DAYS).isBefore(end)
                || (half && !start.equals(end));
        if (invalid) {
            throw new BusinessException(LeaveRequestErrorCode.INVALID_PERIOD);
        }
    }

    /** 차감 일수 계산: 반차 0.5일, 연차는 기간 내 주말·공휴일을 뺀 근무일 수. 근무일이 0 이면 거부. */
    private BigDecimal calculateDays(LeaveCreateRequest request) {
        Set<LocalDate> holidays = holidays(request.startDate(), request.endDate());
        BigDecimal days = BigDecimal.ZERO;
        for (LocalDate date = request.startDate(); !date.isAfter(request.endDate()); date = date.plusDays(1)) {
            boolean weekend = date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
            if (!weekend && !holidays.contains(date)) {
                days = days.add(BigDecimal.ONE);
            }
        }
        if (days.signum() == 0) {
            throw new BusinessException(LeaveRequestErrorCode.INVALID_PERIOD); // 기간이 주말·공휴일뿐이면 신청할 휴가가 없다
        }
        return TYPE_ANNUAL.equals(request.type()) ? days : HALF_DAY;
    }

    /** 기간과 겹치는 공휴일 날짜 집합. */
    public Set<LocalDate> holidays(LocalDate start, LocalDate end) { // 업무일 계산용(홈 결재 D+n 에서도 사용)
        Set<LocalDate> result = new HashSet<>();
        for (CamelHashMap range : mapper.selectHolidayRanges(start, end)) {
            LocalDate from = range.getLocalDate("startDate");
            LocalDate to = range.getLocalDate("endDate");
            for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
                result.add(date);
            }
        }
        return result;
    }

    /** 연차 행을 돌려준다. 없으면 기본 연차로 만든다(동시 생성은 UNIQUE 제약 오류를 무시하고 다시 조회). */
    private CamelHashMap ensureBalance(Long userId, int year, String loginId) {
        CamelHashMap balance = mapper.findBalance(userId, year);
        if (balance != null) {
            return balance;
        }
        try {
            mapper.insertBalance(userId, year, DEFAULT_ANNUAL_DAYS, loginId);
        } catch (DuplicateKeyException ex) {
            // 다른 요청이 먼저 만들었다. 아래에서 다시 조회한다
        }
        return mapper.findBalance(userId, year);
    }

    /**
     * 메소드명 : toBalance
     * 하는 일  : 연차 잔액 응답을 만든다. 잔여 = 총 부여 - 사용 - 승인 대기 일수.
     * @param userId 사용자 PK
     * @param year 기준 연도
     * @param balance 연차 부여·사용 요약 행
     * @return 연차 잔액 응답
     * <pre>
     *  [사용처] 내 연차 조회 메서드
     * </pre>
     */
    private LeaveBalanceResponse toBalance(Long userId, int year, CamelHashMap balance) {
        BigDecimal pending = mapper.sumRequestedDays(userId, firstDay(year), lastDay(year));
        BigDecimal total = balance.getBigDecimal("totalDays");
        BigDecimal used = balance.getBigDecimal("usedDays");
        return new LeaveBalanceResponse(year, total, used, pending, total.subtract(used).subtract(pending));
    }

    /** 잔여 = 부여 - 사용 - 승인 대기. */
    private BigDecimal remaining(CamelHashMap balance, BigDecimal pending) {
        return balance.getBigDecimal("totalDays").subtract(balance.getBigDecimal("usedDays")).subtract(pending);
    }

    /**
     * 메소드명 : firstDay
     * 하는 일  : 해당 연도의 첫날(1월 1일)을 돌려준다.
     * @param year 연도
     * @return 연도 첫날
     * <pre>
     *  [사용처] toBalance
     * </pre>
     */
    private LocalDate firstDay(int year) {
        return Year.of(year).atDay(1);
    }

    /**
     * 메소드명 : lastDay
     * 하는 일  : 해당 연도의 마지막 날(12월 31일)을 돌려준다.
     * @param year 연도
     * @return 연도 마지막 날
     * <pre>
     *  [사용처] toBalance
     * </pre>
     */
    private LocalDate lastDay(int year) {
        return Year.of(year).atMonth(12).atEndOfMonth();
    }

}

/* ============================================================================
 * [코드 리뷰] 휴가 서비스. 데이터 흐름: Controller → 로그인 사용자 → 기간 검증·일수 계산 → 연차 행 잠금 → 잔여·중복 검사 → 저장 → 응답.
 * - 보안 관련: 신청자·일수·상태를 서버가 결정(과다 할당 방지), 남의 신청은 404(IDOR 방지), 관리자 처리는 서버에서 인가 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 승인은 현재 관리자(SYS_ADMIN) 직접 처리다. 전자결재(ApprovalService)와 연계해 결재선 승인으로 바꾸면 부서장 승인이 가능하다(별도 승인·설계 필요).
 * - TODO:[개선안] 연차 부여는 기본 15일 고정이다. 근속 연수별 부여 정책이 정해지면 부여 배치·정책 테이블로 바꾼다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 행 잠금(FOR UPDATE): 같은 사람이 동시에 두 번 신청해도 잔여일 검사가 순서대로 실행되어 한도를 넘지 않는다.
 * 2) 예약 차감: 승인 전 신청 일수를 "승인 대기"로 빼서 잔여를 계산한다. 그래야 대기 중인 신청이 쌓여 한도를 넘는 일을 막는다.
 * ============================================================================
 */
