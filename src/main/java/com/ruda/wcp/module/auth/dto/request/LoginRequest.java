package com.ruda.wcp.module.auth.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.auth.dto.request.LoginRequest
 * 프로그램 목적: 인증 요청을 검증하며 원문을 로그에 남기지 않는다.
 * 주요 기능 : 로그인 ID와 비밀번호 검증
 * 코딩 순서 : JSON 바인딩 → 검증 → Service
 * 변경이력 : 2026.11.12 WCPS 최초작성
 * ============================================================================
 */
public record LoginRequest(
        @JsonProperty("login_id") @NotBlank @Size(max = 50) String loginId,
        @NotBlank @Size(max = 72) String password,
        @JsonProperty("remember_me") boolean rememberMe) {
    @Override
    public String toString() {
        return "LoginRequest[redacted]";
    }
}

/* [코드 리뷰] 개인정보 및 비밀번호는 문자열 표현에서 제외한다.
 * 핵심 개념: Bean Validation은 서버 입력을 검증한다. DTO는 허용된 입력만 받는다. */
