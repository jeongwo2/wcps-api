package com.ruda.wcp.module.mywork.attendance.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.mywork.attendance.AttendanceErrorCode;
import com.ruda.wcp.module.mywork.attendance.dto.response.AttendanceMonthResponse;
import com.ruda.wcp.module.mywork.attendance.dto.response.AttendanceResponse;
import com.ruda.wcp.module.mywork.attendance.mapper.AttendanceMapper;
import com.ruda.wcp.module.mywork.attendance.model.Attendance;
import com.ruda.wcp.global.security.UserIdResolver;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.attendance.service.AttendanceService
 * 프로그램 목적: 일반사용자의 출퇴근 등록과 내 근태 현황 조회를 처리한다.
 *  - 업무 설명: 하루에 출근 1회·퇴근 1회만 등록할 수 있다. 출근이 9시를 넘으면 지각(LATE), 지각이 아닌데 18시 전에 퇴근하면 조퇴(EARLY_LEAVE)다.
 *               시각은 서버(Asia/Seoul) 기준이며 요청으로 받지 않는다(조작 방지).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 오늘 근태 조회  2) 출근·퇴근 등록  3) 월별 근태 현황과 요약
 * 코딩 순서 : ① 로그인 사용자 확인 → ② 오늘 기록 조회 → ③ 규칙 검사(중복·순서) → ④ 저장
 *  - 책임      : 근태 업무 규칙 (SQL 은 AttendanceMapper)
 *  - 허용 의존 : global, module.mywork.attendance 내부
 *  - 변경 영향 : /api/portal/attendance, tb_attendance
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 근태 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class AttendanceService {

    /** 정시 출근(이후 출근은 지각)과 정시 퇴근(이전 퇴근은 조퇴) 기준 시각. */
    private static final LocalTime WORK_START = LocalTime.of(9, 0);
    private static final LocalTime WORK_END = LocalTime.of(18, 0);

    private static final String STATUS_NORMAL = "NORMAL";
    private static final String STATUS_LATE = "LATE";
    private static final String STATUS_EARLY_LEAVE = "EARLY_LEAVE";

    private final AttendanceMapper mapper;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)
    private final CurrentUserProvider currentUserProvider;

    /**
     * 메소드명 : today
     * 하는 일  : 오늘의 내 출퇴근 상태를 반환한다. 기록이 없으면 statusCode NONE.
     * <pre>[사용처] AttendanceController.today</pre>
     */
    public AttendanceResponse today() {
        Long userId = currentUserId();
        LocalDate today = DateTimeUtils.today();
        Attendance record = mapper.findByDate(userId, today);
        return record == null ? AttendanceResponse.none(today) : AttendanceResponse.from(record);
    }

    /**
     * 메소드명 : checkIn
     * 하는 일  : 오늘 출근을 등록한다. 9시를 넘으면 LATE 로 기록한다.
     * @throws BusinessException ATD_001 이미 출근함
     * <pre>[사용처] AttendanceController.checkIn</pre>
     */
    @Transactional
    public AttendanceResponse checkIn(String clientIp) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        LocalDateTime now = DateTimeUtils.now();
        if (mapper.findByDate(userId, now.toLocalDate()) != null) {
            throw new BusinessException(AttendanceErrorCode.ALREADY_CHECKED_IN);
        }
        Attendance record = new Attendance();
        record.setUserId(userId);
        record.setWorkDate(now.toLocalDate());
        record.setCheckInAt(now);
        record.setStatusCode(now.toLocalTime().isAfter(WORK_START) ? STATUS_LATE : STATUS_NORMAL);
        record.setInIp(clientIp); // 사내망 출근 증적 (Service 는 HTTP 객체를 쓰지 않으므로 Controller 가 IP 를 넘긴다)
        record.markCreatedBy(loginId);
        try {
            mapper.insert(record);
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(AttendanceErrorCode.ALREADY_CHECKED_IN); // 동시 요청이 UNIQUE 제약에서 걸린 경우
        }
        return AttendanceResponse.from(record);
    }

    /**
     * 메소드명 : checkOut
     * 하는 일  : 오늘 퇴근을 등록한다. 지각이 아니고 18시 전이면 EARLY_LEAVE 로 바꾼다.
     * @throws BusinessException ATD_002 출근 기록 없음, ATD_003 이미 퇴근함
     * <pre>[사용처] AttendanceController.checkOut</pre>
     */
    @Transactional
    public AttendanceResponse checkOut(String clientIp) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        LocalDateTime now = DateTimeUtils.now();
        Attendance record = mapper.findByDate(userId, now.toLocalDate());
        if (record == null) {
            throw new BusinessException(AttendanceErrorCode.NOT_CHECKED_IN);
        }
        if (record.getCheckOutAt() != null) {
            throw new BusinessException(AttendanceErrorCode.ALREADY_CHECKED_OUT);
        }
        String status = record.getStatusCode();
        if (!STATUS_LATE.equals(status) && now.toLocalTime().isBefore(WORK_END)) {
            status = STATUS_EARLY_LEAVE;
        }
        // 영향 행이 0 이면 다른 요청이 먼저 퇴근을 등록한 것이다(동시 요청)
        if (mapper.updateCheckOut(userId, now.toLocalDate(), now, status, loginId, clientIp) == 0) {
            throw new BusinessException(AttendanceErrorCode.ALREADY_CHECKED_OUT);
        }
        return AttendanceResponse.from(mapper.findByDate(userId, now.toLocalDate()));
    }

    /**
     * 메소드명 : month
     * 하는 일  : 월별 내 근태 목록과 요약(출근일수·지각·조퇴)을 반환한다.
     * @param month yyyy-MM
     * @throws BusinessException COM_400 월 형식 오류
     * <pre>[사용처] AttendanceController.month</pre>
     */
    public AttendanceMonthResponse month(String month) {
        YearMonth value = DateTimeUtils.parseYearMonth(month)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.INVALID_INPUT));
        List<AttendanceResponse> records = mapper.list(currentUserId(), value.atDay(1), value.atEndOfMonth())
                .stream().map(AttendanceResponse::from).toList();
        int late = (int) records.stream().filter(item -> STATUS_LATE.equals(item.statusCode())).count();
        int early = (int) records.stream().filter(item -> STATUS_EARLY_LEAVE.equals(item.statusCode())).count();
        return new AttendanceMonthResponse(month, records, records.size(), late, early);
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MonthlySummary(int attendedDays, int lateDays, int earlyLeaveDays) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MonthlyAttendance(String ym, MonthlySummary summary, List<WeekDay> days, String coverage) { }

    /** 기존 월별 출퇴근 원천으로 달력의 모든 날짜를 채운다. NONE은 결근 판정이 아니다. */
    public MonthlyAttendance monthly(String ym) {
        AttendanceMonthResponse source = month(ym);
        YearMonth value = DateTimeUtils.parseYearMonth(ym)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.INVALID_INPUT));
        Map<LocalDate, AttendanceResponse> saved = source.records().stream()
                .collect(Collectors.toMap(AttendanceResponse::workDate, item -> item));
        List<WeekDay> days = value.atDay(1).datesUntil(value.atEndOfMonth().plusDays(1))
                .map(date -> saved.getOrDefault(date, AttendanceResponse.none(date)))
                .map(item -> new WeekDay(item.workDate(), item.checkInAt(), item.checkOutAt(), item.statusCode()))
                .toList();
        return new MonthlyAttendance(ym,
                new MonthlySummary(source.workDays(), source.lateCount(), source.earlyLeaveCount()),
                days, "RAW_ATTENDANCE_ONLY");
    }

    /** 본인 출퇴근 기록을 기간·페이지 기준으로 조회한다. */
    public PageResponse<AttendanceResponse> records(LocalDate from, LocalDate to, String attType,
            int page, int size, String sort) {
        if (from == null || to == null || from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > 366
                || (attType != null && !attType.isBlank()) || page < 1 || page > PageCondition.MAX_PAGE || size < 1
                || size > PageCondition.MAX_SIZE
                || (!"work_date,asc".equals(sort) && !"work_date,desc".equals(sort))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        PageCondition paging = new PageCondition();
        paging.setPage(page);
        paging.setSize(size);
        Long userId = currentUserId();
        long total = mapper.countRecords(userId, from, to);
        return PageResponse.ofLoaded(total, paging, () -> mapper.listRecords(userId, from, to, sort,
                size, paging.getOffset()).stream().map(AttendanceResponse::from).toList());
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record WeekDay(LocalDate workDate, LocalDateTime checkInAt, LocalDateTime checkOutAt,
            String statusCode) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record WeeklyReport(LocalDate weekStart, LocalDate weekEnd, LocalDateTime serverTime,
            List<WeekDay> days, String coverage) { }

    /** 근로시간 정책을 적용하기 전, 본인 출퇴근 원본 기록만 7일로 정렬해 제공한다. */
    public WeeklyReport weeklyReport(LocalDate weekStart) {
        LocalDate currentWeek = DateTimeUtils.today().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (weekStart == null || weekStart.getDayOfWeek() != DayOfWeek.MONDAY
                || weekStart.isAfter(currentWeek) || weekStart.isBefore(currentWeek.minusWeeks(11))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        LocalDate weekEnd = weekStart.plusDays(6);
        Map<LocalDate, AttendanceResponse> saved = mapper.list(currentUserId(), weekStart, weekEnd).stream()
                .map(AttendanceResponse::from)
                .collect(Collectors.toMap(AttendanceResponse::workDate, item -> item));
        List<WeekDay> days = weekStart.datesUntil(weekEnd.plusDays(1))
                .map(date -> saved.getOrDefault(date, AttendanceResponse.none(date)))
                .map(item -> new WeekDay(item.workDate(), item.checkInAt(), item.checkOutAt(), item.statusCode()))
                .toList();
        return new WeeklyReport(weekStart, weekEnd, DateTimeUtils.now(), days, "RAW_ATTENDANCE_ONLY");
    }

    /**
     * 메소드명 : currentUserId
     * 하는 일  : 로그인한 사용자의 PK 를 돌려준다. 로그인 ID 는 CurrentUserProvider 에서 얻는다.
     * @return 사용자 PK
     * @throws BusinessException COM_401
     * <pre>
     *  [사용처] 출퇴근 기록 메서드
     * </pre>
     */
    private Long currentUserId() {
        return userIdResolver.requireUserId(currentUserProvider.getLoginId());
    }

}

/* ============================================================================
 * [코드 리뷰] 출퇴근 서비스. 데이터 흐름: Controller → 로그인 사용자 → 오늘 기록 조회 → 규칙 검사 → INSERT/UPDATE → 응답.
 * - 보안 관련: 시각·사용자를 요청으로 받지 않고 서버가 결정(조작·IDOR 방지), UNIQUE 제약으로 동시 중복 방지 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 근무 시각(9시·18시)·휴일·재택 등 정책은 현재 상수다. 정책이 늘면 시스템 설정(tb_sys_config)으로 옮긴다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 서버 시각 사용: 출근 시각을 화면에서 받으면 사용자가 바꿔 보낼 수 있다. 서버 시계로만 기록한다.
 * 2) UNIQUE 제약: (사용자, 근무일) 조합을 DB 가 한 건으로 강제한다. 동시에 두 번 눌러도 한 건만 저장된다.
 * ============================================================================
 */
