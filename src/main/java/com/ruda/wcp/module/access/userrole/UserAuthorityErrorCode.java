package com.ruda.wcp.module.access.userrole;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 권한별 사원 업무 오류 코드 (UAU_xxx).
 * 대상 없음(COM_404)·버전 충돌(COM_409)·권한 없음(COM_403)은 공통 CommonErrorCode 를 재사용한다.
 */
@Getter
@RequiredArgsConstructor
public enum UserAuthorityErrorCode implements ErrorCode {

    AUTHORITY_ALREADY_GRANTED(HttpStatus.CONFLICT, "UAU_001", "이미 부여된 권한그룹입니다."),
    INVALID_VALID_PERIOD(HttpStatus.BAD_REQUEST, "UAU_002", "권한 유효 종료일은 시작일보다 빠를 수 없습니다."),
    SYSTEM_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "UAU_003", "사용할 수 없는 시스템입니다."),
    ROLE_GROUP_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "UAU_004", "사용할 수 없는 권한그룹입니다."),
    INVALID_CHANGE_REQUEST(HttpStatus.BAD_REQUEST, "UAU_005", "변경 요청 값이 올바르지 않습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
