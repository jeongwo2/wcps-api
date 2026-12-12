package com.ruda.wcp.module.master.sysconfig;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.sysconfig.SysConfigErrorCode
 * 프로그램 목적: 시스템 환경설정 업무 오류 코드
 *  - 업무 설명: 접두어 SCF. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum SysConfigErrorCode implements ErrorCode {

    CONFIG_NOT_FOUND(HttpStatus.NOT_FOUND, "SCF_001", "환경설정을 찾을 수 없습니다."),
    CONFIG_DUPLICATED(HttpStatus.CONFLICT, "SCF_002", "이미 등록된 설정 키입니다."),
    CONFIG_INVALID_VALUE(HttpStatus.BAD_REQUEST, "SCF_003", "설정 값이 값 유형 또는 비밀 설정 규칙에 맞지 않습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
