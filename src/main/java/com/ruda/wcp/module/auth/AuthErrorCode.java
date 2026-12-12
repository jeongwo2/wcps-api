package com.ruda.wcp.module.auth;

import org.springframework.http.HttpStatus;
import com.ruda.wcp.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.auth.AuthErrorCode
 * 프로그램 목적: 인증 실패 시 계정 존재 여부를 드러내지 않는다.
 * 주요 기능 : 공통 인증 실패 메시지
 * 코딩 순서 : Service → GlobalExceptionHandler
 * 변경이력 : 2026.11.12 WCPS 최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum AuthErrorCode implements ErrorCode {
    INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "AUTH_001", "아이디 또는 비밀번호를 확인해 주세요."),
    ACCOUNT_REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "AUTH_002", "계정 요청을 찾을 수 없습니다."),
    ACCOUNT_REQUEST_STATUS_INVALID(HttpStatus.CONFLICT, "AUTH_003", "이미 처리된 요청이거나 상태를 변경할 수 없습니다."),
    ACCOUNT_REQUEST_RATE_LIMITED(HttpStatus.TOO_MANY_REQUESTS, "AUTH_004", "요청이 많습니다. 잠시 후 다시 시도해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}

/* [코드 리뷰] 사용자 존재 여부와 계정 상태는 같은 메시지로 처리한다.
 * 핵심 개념: 오류 코드는 클라이언트 분기에 사용한다. 단일 메시지는 계정 열거를 어렵게 한다. */
