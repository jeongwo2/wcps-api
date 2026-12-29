package com.ruda.wcp.module.operation.log.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.operation.log.dto.request.ErrorLogStatusRequest;
import com.ruda.wcp.module.operation.log.dto.request.LogSearchRequest;
import com.ruda.wcp.module.operation.log.dto.response.AccessDenialResponse;
import com.ruda.wcp.module.operation.log.dto.response.AuthorityHistoryResponse;
import com.ruda.wcp.module.operation.log.dto.response.ErrorLogResponse;
import com.ruda.wcp.module.operation.log.dto.response.LoginHistoryResponse;
import com.ruda.wcp.module.operation.log.dto.response.PersonalAccessLogResponse;
import com.ruda.wcp.module.operation.log.dto.response.UsageStatsResponse;
import com.ruda.wcp.module.operation.log.service.OperationLogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.controller.OperationLogController
 * 프로그램 목적: 운영·감사 이력 조회 API. 조회는 모두 GET, 변경은 오류 로그 조치 상태 PATCH 하나뿐이다.
 *  - 업무 설명: /api/operation 하위. 업무 로직·try-catch 없이 Service 에 위임한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "운영·감사 이력")
@Slf4j
@RestController
@RequestMapping("/api/operation")
@RequiredArgsConstructor
public class OperationLogController {

    private final OperationLogService operationLogService;

    /**
     * 메소드명 : getLoginHistories
     * 하는 일  : GET /api/operation/login-histories 요청을 받아 operationLogService.getLoginHistories 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<LoginHistoryResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/login-histories 호출
     * </pre>
     */
    @Operation(summary = "사용자 접속 이력 조회 (keyword: 로그인 ID, code: SUCCESS/FAIL)")
    @GetMapping("/login-histories")
    public CommonResponse<PageResponse<LoginHistoryResponse>> getLoginHistories(
            @Valid @ModelAttribute LogSearchRequest condition) {
        log.info("[Controller] OperationLogController.getLoginHistories request");
        return CommonResponse.ok(operationLogService.getLoginHistories(condition));
    }

    /**
     * 메소드명 : getPersonalAccessLogs
     * 하는 일  : GET /api/operation/personal-data-access-logs 요청을 받아 operationLogService.getPersonalAccessLogs 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<PersonalAccessLogResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/personal-data-access-logs 호출
     * </pre>
     */
    @Operation(summary = "개인정보 접근 이력 조회 (keyword: 접근자 로그인 ID, code: VIEW/EXPORT/PRINT)")
    @GetMapping("/personal-data-access-logs")
    public CommonResponse<PageResponse<PersonalAccessLogResponse>> getPersonalAccessLogs(
            @Valid @ModelAttribute LogSearchRequest condition) {
        log.info("[Controller] OperationLogController.getPersonalAccessLogs request");
        return CommonResponse.ok(operationLogService.getPersonalAccessLogs(condition));
    }

    /**
     * 메소드명 : getErrorLogs
     * 하는 일  : GET /api/operation/error-logs 요청을 받아 operationLogService.getErrorLogs 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<ErrorLogResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/error-logs 호출
     * </pre>
     */
    @Operation(summary = "시스템 오류 로그 조회 (keyword: traceId, code: OPEN/IN_PROGRESS/CLOSED)")
    @GetMapping("/error-logs")
    public CommonResponse<PageResponse<ErrorLogResponse>> getErrorLogs(
            @Valid @ModelAttribute LogSearchRequest condition) {
        log.info("[Controller] OperationLogController.getErrorLogs request");
        return CommonResponse.ok(operationLogService.getErrorLogs(condition));
    }

    /**
     * 메소드명 : updateErrorLogStatus
     * 하는 일  : PATCH /api/operation/error-logs/{sysLogId}/status 요청을 받아 operationLogService.updateErrorLogStatus 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysLogId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/operation/error-logs/{sysLogId}/status 호출
     * </pre>
     */
    @Operation(summary = "오류 로그 조치 상태 변경")
    @PatchMapping("/error-logs/{sysLogId}/status")
    public CommonResponse<Void> updateErrorLogStatus(@PathVariable @Positive Long sysLogId,
            @Valid @RequestBody ErrorLogStatusRequest request) {
        log.info("[Controller] OperationLogController.updateErrorLogStatus request");
        operationLogService.updateErrorLogStatus(sysLogId, request);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : getAccessDenials
     * 하는 일  : GET /api/operation/access-denials 요청을 받아 operationLogService.getAccessDenials 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<AccessDenialResponse>
     * <pre>
     *  [사용처] 접속 이력 조회의 접근 차단 탭에서 GET /api/operation/access-denials 호출
     * </pre>
     */
    @Operation(summary = "접근 통제(401·403) 이력 조회 (keyword: 로그인 ID)")
    @GetMapping("/access-denials")
    public CommonResponse<PageResponse<AccessDenialResponse>> getAccessDenials(
            @Valid @ModelAttribute LogSearchRequest condition) {
        log.info("[Controller] OperationLogController.getAccessDenials request");
        return CommonResponse.ok(operationLogService.getAccessDenials(condition));
    }

    /**
     * 메소드명 : getUsageStats
     * 하는 일  : GET /api/operation/usage-stats 요청을 받아 operationLogService.getUsageStats 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param days 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - UsageStatsResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/usage-stats 호출
     * </pre>
     */
    @Operation(summary = "시스템 사용현황 통계 (최근 N일, 기본 7일)")
    @GetMapping("/usage-stats")
    public CommonResponse<UsageStatsResponse> getUsageStats(
            @RequestParam(defaultValue = "7") @Min(1) @Max(90) int days) {
        log.info("[Controller] OperationLogController.getUsageStats request");
        return CommonResponse.ok(operationLogService.getUsageStats(days));
    }

    /**
     * 메소드명 : getAuthorityHistories
     * 하는 일  : GET /api/operation/authority-histories 요청을 받아 operationLogService.getAuthorityHistories 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<AuthorityHistoryResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/authority-histories 호출
     * </pre>
     */
    @Operation(summary = "사용자 권한 변경 이력 조회 (keyword: 대상 로그인 ID, code: GRANT/UPDATE_PERIOD/REVOKE)")
    @GetMapping("/authority-histories")
    public CommonResponse<PageResponse<AuthorityHistoryResponse>> getAuthorityHistories(
            @Valid @ModelAttribute LogSearchRequest condition) {
        log.info("[Controller] OperationLogController.getAuthorityHistories request");
        return CommonResponse.ok(operationLogService.getAuthorityHistories(condition));
    }
}

/* ============================================================================
 * [코드 리뷰] 운영·감사 로그 컨트롤러(/api/operation). 접속·개인정보 접근·오류·접근 거부·권한 변경 이력 조회, 사용 통계, 오류 조치 상태 변경.
 * - 사용처: 운영 로그 조회 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
