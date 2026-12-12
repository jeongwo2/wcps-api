package com.ruda.wcp.module.content.filepolicy;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.filepolicy.FilePolicyErrorCode
 * 프로그램 목적: 파일 업로드 정책 업무 오류 코드
 *  - 업무 설명: 접두어 FPL. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum FilePolicyErrorCode implements ErrorCode {

    POLICY_NOT_FOUND(HttpStatus.NOT_FOUND, "FPL_001", "파일 업로드 정책을 찾을 수 없습니다."),
    POLICY_DUPLICATED(HttpStatus.CONFLICT, "FPL_002", "이미 등록된 정책 코드입니다."),
    EXTENSION_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "FPL_003", "실행 가능한 확장자는 허용할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
