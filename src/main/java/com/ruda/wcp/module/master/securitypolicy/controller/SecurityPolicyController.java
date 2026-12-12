package com.ruda.wcp.module.master.securitypolicy.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.master.securitypolicy.dto.request.SecurityPolicyUpdateRequest;
import com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyResponse;
import com.ruda.wcp.module.master.securitypolicy.service.SecurityPolicyService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.securitypolicy.controller.SecurityPolicyController
 * 프로그램 목적: 로그인·보안 정책 REST API (/api/master/security-policy). 시스템당 1건이라 PK 없이 조회·수정한다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "로그인·보안 정책")
@Slf4j
@RestController
@RequestMapping("/api/master/security-policy")
@RequiredArgsConstructor
public class SecurityPolicyController {

    private final SecurityPolicyService securityPolicyService;

    /**
     * 메소드명 : getPolicy
     * 하는 일  : GET /api/master/security-policy 요청을 받아 securityPolicyService.getPolicy 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - SecurityPolicyResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/master/security-policy 호출
     * </pre>
     */
    @Operation(summary = "보안 정책 조회")
    @GetMapping
    public CommonResponse<SecurityPolicyResponse> getPolicy() {
        log.info("[Controller] SecurityPolicyController.getPolicy request");
        return CommonResponse.ok(securityPolicyService.getPolicy());
    }

    /**
     * 메소드명 : updatePolicy
     * 하는 일  : PUT /api/master/security-policy 요청을 받아 securityPolicyService.updatePolicy 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SecurityPolicyResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/master/security-policy 호출
     * </pre>
     */
    @Operation(summary = "보안 정책 수정")
    @PutMapping
    public CommonResponse<SecurityPolicyResponse> updatePolicy(@Valid @RequestBody SecurityPolicyUpdateRequest request) {
        log.info("[Controller] SecurityPolicyController.updatePolicy request");
        return CommonResponse.ok(securityPolicyService.updatePolicy(request));
    }
}

/* ============================================================================
 * [코드 리뷰] 보안 정책 컨트롤러(/api/master/security-policy). 정책 1건 조회·수정.
 * - 사용처: 보안 정책 관리 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
