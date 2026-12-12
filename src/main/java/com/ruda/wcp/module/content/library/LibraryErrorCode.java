package com.ruda.wcp.module.content.library;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.LibraryErrorCode
 * 프로그램 목적: 통합 자료실·파일 관리 업무 오류 코드
 *  - 업무 설명: 접두어 LIB. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum LibraryErrorCode implements ErrorCode {

    FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "LIB_001", "자료실 파일을 찾을 수 없습니다."),
    EXTENSION_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "LIB_002", "파일 업로드 정책에서 허용하지 않는 확장자입니다."),
    INVALID_FILE_NAME(HttpStatus.BAD_REQUEST, "LIB_003", "파일명에 사용할 수 없는 문자가 있거나 확장자가 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
