package com.ruda.wcp.module.system.application;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 시스템 관리 업무 오류 코드 (SYS_xxx).
 * 대상 없음(COM_404)·버전 충돌(COM_409)·권한 없음(COM_403)은 공통 CommonErrorCode 를 재사용한다.
 */
@Getter
@RequiredArgsConstructor
public enum SystemErrorCode implements ErrorCode {

    SYSTEM_CODE_DUPLICATED(HttpStatus.CONFLICT, "SYS_001", "이미 사용 중인 시스템 코드입니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
