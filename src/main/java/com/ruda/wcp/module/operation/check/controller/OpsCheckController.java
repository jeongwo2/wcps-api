package com.ruda.wcp.module.operation.check.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.operation.check.dto.request.OpsCheckSearchRequest;
import com.ruda.wcp.module.operation.check.dto.response.OpsCheckResponse;
import com.ruda.wcp.module.operation.check.service.OpsCheckService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.check.controller.OpsCheckController
 * 프로그램 목적: 백업·정합성 점검 REST API (/api/operation/checks)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "백업·정합성 점검")
@Slf4j
@RestController
@RequestMapping("/api/operation/checks")
@RequiredArgsConstructor
public class OpsCheckController {

    private final OpsCheckService opsCheckService;

    /**
     * 메소드명 : getChecks
     * 하는 일  : GET /api/operation/checks 요청을 받아 opsCheckService.getChecks 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<OpsCheckResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/checks 호출
     * </pre>
     */
    @Operation(summary = "점검 항목 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<OpsCheckResponse>> getChecks(@Valid @ModelAttribute OpsCheckSearchRequest condition) {
        log.info("[Controller] OpsCheckController.getChecks request");
        return CommonResponse.ok(opsCheckService.getChecks(condition));
    }

    /**
     * 메소드명 : run
     * 하는 일  : POST /api/operation/checks/{checkId}/run 요청을 받아 opsCheckService.run 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param checkId 경로 변수
     * @return 공통 응답(CommonResponse) - OpsCheckResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/operation/checks/{checkId}/run 호출
     * </pre>
     */
    @Operation(summary = "점검 실행 (정합성은 즉시 점검, 백업은 실행 요청 기록)")
    @PostMapping("/{checkId}/run")
    public CommonResponse<OpsCheckResponse> run(@PathVariable @Positive Long checkId) {
        log.info("[Controller] OpsCheckController.run request");
        return CommonResponse.ok(opsCheckService.run(checkId));
    }
}

/* ============================================================================
 * [코드 리뷰] 운영 점검 컨트롤러(/api/operation/checks). 점검 목록 조회와 점검 실행.
 * - 사용처: 백업·정합성 점검 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
