package com.ruda.wcp.module.master.securitypolicy;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.securitypolicy.SecurityPolicyErrorCode
 * 프로그램 목적: 로그인·보안 정책 업무 오류 코드
 *  - 업무 설명: 접두어 SPL. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum SecurityPolicyErrorCode implements ErrorCode {

    POLICY_NOT_FOUND(HttpStatus.NOT_FOUND, "SPL_001", "보안 정책이 등록되어 있지 않습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
