package com.ruda.wcp.module.system.appointment.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentBulkRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentCreateRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentSearchRequest;
import com.ruda.wcp.module.system.appointment.dto.request.AppointmentUpdateRequest;
import com.ruda.wcp.module.system.appointment.dto.request.ConcurrentSearchRequest;
import com.ruda.wcp.module.system.appointment.dto.response.AppointmentResponses;
import com.ruda.wcp.module.system.appointment.service.AppointmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.controller.AppointmentController
 * 프로그램 목적: 인사발령 관리(UOM_APPT_MGT) REST API (/api/admin/appointments, /api/admin/concurrent-assignments, /api/admin/users/{id}/assignments)
 *  - 책임      : 요청 검증(@Valid)과 응답 변환만 한다. 관리자 인가와 업무 규칙은 Service 가 판단한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 * 원칙: 업무 로직·try-catch 없음. 오류 응답은 GlobalExceptionHandler, HTTP 객체는 여기서만 다루고 Service 에는 IP 문자열만 넘긴다.
 */
@Tag(name = "관리자 - 인사발령 관리")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin")
@Validated // @PathVariable·@RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class AppointmentController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final AppointmentService appointmentService;

    @Operation(summary = "발령 상태별 건수")
    @GetMapping("/appointments/summary")
    public CommonResponse<AppointmentResponses.Summary> getSummary(@Valid @ModelAttribute AppointmentSearchRequest condition) {
        return CommonResponse.ok(appointmentService.getSummary(condition));
    }

    @Operation(summary = "발령 목록 조회")
    @GetMapping("/appointments")
    public CommonResponse<PageResponse<AppointmentResponses.ListItem>> getList(
            @Valid @ModelAttribute AppointmentSearchRequest condition) {
        return CommonResponse.ok(appointmentService.getList(condition));
    }

    @Operation(summary = "발령 상세 조회")
    @GetMapping("/appointments/{id}")
    public CommonResponse<AppointmentResponses.Detail> getDetail(@PathVariable("id") @Positive Long apptId) {
        return CommonResponse.ok(appointmentService.getDetail(apptId));
    }

    @Operation(summary = "발령 사전 검증(저장 안 함)")
    @PostMapping("/appointments/validate")
    public CommonResponse<AppointmentResponses.Validation> validate(@Valid @RequestBody AppointmentCreateRequest request) {
        return CommonResponse.ok(appointmentService.validate(request));
    }

    @Operation(summary = "발령 등록(적용일이 오늘 이전이면 즉시 적용)")
    @PostMapping("/appointments")
    public ResponseEntity<CommonResponse<AppointmentResponses.Created>> create(@Valid @RequestBody AppointmentCreateRequest request) {
        AppointmentResponses.Created created = appointmentService.create(request);
        return ResponseEntity.created(URI.create("/api/admin/appointments/" + created.apptId())).body(CommonResponse.ok(created));
    }

    @Operation(summary = "발령 수정(적용대기·수기만)")
    @PutMapping("/appointments/{id}")
    public CommonResponse<AppointmentResponses.Saved> update(@PathVariable("id") @Positive Long apptId,
            @Valid @RequestBody AppointmentUpdateRequest request) {
        return CommonResponse.ok(appointmentService.update(apptId, request));
    }

    @Operation(summary = "선택 발령 일괄 취소")
    @PostMapping("/appointments/cancel")
    public CommonResponse<AppointmentResponses.BulkResult> cancel(@Valid @RequestBody AppointmentBulkRequest request) {
        return CommonResponse.ok(appointmentService.cancelBulk(request));
    }

    @Operation(summary = "선택 발령 일괄 즉시적용")
    @PostMapping("/appointments/apply")
    public CommonResponse<AppointmentResponses.BulkResult> apply(@Valid @RequestBody AppointmentBulkRequest request) {
        return CommonResponse.ok(appointmentService.applyBulk(request));
    }

    @Operation(summary = "겸직 현황 조회")
    @GetMapping({ "/concurrent-assignments", "/appointments/concurrents" })
    public CommonResponse<PageResponse<AppointmentResponses.Concurrent>> getConcurrents(
            @Valid @ModelAttribute ConcurrentSearchRequest condition) {
        return CommonResponse.ok(appointmentService.getConcurrents(condition));
    }

    @Operation(summary = "대상자 현재 소속 조회")
    @GetMapping("/users/{id}/assignments")
    public CommonResponse<AppointmentResponses.Assignment> getAssignments(@PathVariable("id") @Positive Long userId,
            @RequestParam(name = "base_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baseDate) {
        return CommonResponse.ok(appointmentService.getAssignments(userId, baseDate));
    }

    @GetMapping("/appointments/targets/{id}")
    public CommonResponse<AppointmentResponses.Assignment> getTargetAssignments(@PathVariable("id") @Positive Long userId,
            @RequestParam(name = "apply_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate applyDate) {
        return CommonResponse.ok(appointmentService.getAssignments(userId, applyDate));
    }

    @Operation(summary = "발령 엑셀 다운로드(조회 조건 유지)")
    @PostMapping("/appointments/export")
    public ResponseEntity<byte[]> export(@Valid @RequestBody AppointmentSearchRequest condition, HttpServletRequest request) {
        ExportFile file = appointmentService.export(condition, WebRequestUtils.getClientIp(request));
        return ResponseEntity.ok()
                .contentType(XLSX)
                // 공통 SecureFileUtils: 한글 파일명 인코딩 + 헤더 인젝션 방지
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }
}
