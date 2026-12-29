package com.ruda.wcp.module.mywork.attendance.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.mywork.attendance.dto.response.AttendanceMonthResponse;
import com.ruda.wcp.module.mywork.attendance.dto.response.AttendanceResponse;
import com.ruda.wcp.module.mywork.attendance.service.AttendanceService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import com.ruda.wcp.global.validation.ValidationPatterns;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.attendance.controller.AttendanceController
 * 프로그램 목적: 출퇴근 등록·내 근태 현황 REST API(/api/portal/attendance) 요청을 AttendanceService 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 본인 판단·근태 규칙은 Service 가 한다.
 *  - 사용처    : 출퇴근 등록, 내 근태 현황 화면 (메뉴 MYW_ATT)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "근태 관리(일반사용자)")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal/attendance")
@Validated // @RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class AttendanceController {

    private final AttendanceService attendanceService;

    /**
     * 메소드명 : today
     * 하는 일  : GET /api/portal/attendance/today 요청을 받아 attendanceService.today 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - AttendanceResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/attendance/today 호출
     * </pre>
     */
    @Operation(summary = "오늘 내 출퇴근 상태")
    @GetMapping("/today")
    public CommonResponse<AttendanceResponse> today() {
        log.info("[Controller] AttendanceController.today request");
        return CommonResponse.ok(attendanceService.today());
    }

    /**
     * 메소드명 : checkIn
     * 하는 일  : POST /api/portal/attendance/check-in 요청을 받아 attendanceService.checkIn 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - AttendanceResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/portal/attendance/check-in 호출
     * </pre>
     */
    @Operation(summary = "출근 등록(서버 시각 기준, 9시 이후는 지각)")
    @PostMapping("/check-in")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<AttendanceResponse> checkIn(HttpServletRequest httpRequest) {
        log.info("[Controller] AttendanceController.checkIn request");
        return CommonResponse.ok(attendanceService.checkIn(WebRequestUtils.getClientIp(httpRequest)));
    }

    /**
     * 메소드명 : checkOut
     * 하는 일  : POST /api/portal/attendance/check-out 요청을 받아 attendanceService.checkOut 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - AttendanceResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/portal/attendance/check-out 호출
     * </pre>
     */
    @Operation(summary = "퇴근 등록(서버 시각 기준, 18시 이전은 조퇴)")
    @PostMapping("/check-out")
    public CommonResponse<AttendanceResponse> checkOut(HttpServletRequest httpRequest) {
        log.info("[Controller] AttendanceController.checkOut request");
        return CommonResponse.ok(attendanceService.checkOut(WebRequestUtils.getClientIp(httpRequest)));
    }

    /**
     * 메소드명 : month
     * 하는 일  : GET /api/portal/attendance 요청을 받아 attendanceService.month 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param month 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - AttendanceMonthResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/attendance 호출
     * </pre>
     */
    @Operation(summary = "월별 내 근태 현황(month=yyyy-MM)")
    @GetMapping
    public CommonResponse<AttendanceMonthResponse> month(
            @RequestParam @Pattern(regexp = ValidationPatterns.YEAR_MONTH) String month) {
        log.info("[Controller] AttendanceController.month request");
        return CommonResponse.ok(attendanceService.month(month));
    }

    /** 월별 본인 출퇴근 원본 기록을 달력 날짜에 맞춰 반환한다. */
    @GetMapping("/monthly")
    public ResponseEntity<CommonResponse<AttendanceService.MonthlyAttendance>> monthly(
            @RequestParam(name = "ym") @Pattern(regexp = ValidationPatterns.YEAR_MONTH) String ym) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(attendanceService.monthly(ym)));
    }

    /** 현재 저장된 본인 출퇴근 기록을 날짜 범위로 조회한다. */
    @GetMapping("/records")
    public CommonResponse<PageResponse<AttendanceResponse>> records(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "att_type", required = false) String attType,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(defaultValue = "work_date,desc") @Pattern(regexp = "work_date,asc|work_date,desc") String sort) {
        return CommonResponse.ok(attendanceService.records(from, to, attType, page, size, sort));
    }

    /** 최근 12주 본인 출퇴근 원본 기록. 근로시간 합계는 정책 확정 후 제공한다. */
    @GetMapping("/weekly-report")
    public ResponseEntity<CommonResponse<AttendanceService.WeeklyReport>> weeklyReport(
            @RequestParam(name = "week_start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(attendanceService.weeklyReport(weekStart)));
    }
}

/* ============================================================================
 * [코드 리뷰] 근태 컨트롤러. 데이터 흐름: 요청 → 검증 → AttendanceService → CommonResponse. 출퇴근 등록은 본문 없이 호출하며 서버가 시각·사용자를 정한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 본문 없는 POST: 필요한 값(시각·사용자)을 모두 서버가 알고 있어 요청이 단순하고 위조할 값이 없다.
 * 2) CSRF: POST 는 상태를 바꾸므로 공통 설정의 CSRF 토큰 검사를 통과해야 한다.
 * ============================================================================
 */
