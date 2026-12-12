package com.ruda.wcp.module.operation.check;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.check.OpsCheckErrorCode
 * 프로그램 목적: 백업·정합성 점검 업무 오류 코드
 *  - 업무 설명: 접두어 CHK. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum OpsCheckErrorCode implements ErrorCode {

    CHECK_NOT_FOUND(HttpStatus.NOT_FOUND, "CHK_001", "점검 항목을 찾을 수 없습니다."),
    CHECK_NOT_RUNNABLE(HttpStatus.CONFLICT, "CHK_002", "사용 중인 점검 항목만 실행할 수 있습니다."),
    CHECK_NOT_SUPPORTED(HttpStatus.BAD_REQUEST, "CHK_003", "점검 로직이 없는 항목입니다. 점검 코드를 확인해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
