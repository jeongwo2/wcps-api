package com.ruda.wcp.module.system.user;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 사용자 관리 업무 오류 코드 (USR_xxx). */
@Getter
@RequiredArgsConstructor
public enum UserErrorCode implements ErrorCode {

    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "USR_001", "사용자를 찾을 수 없습니다."),
    LOGIN_ID_DUPLICATED(HttpStatus.CONFLICT, "USR_002", "이미 사용 중인 로그인 ID 입니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "USR_003", "다른 사용자가 먼저 수정했습니다. 다시 조회한 뒤 수정해 주세요."),
    DEPARTMENT_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "USR_004", "사용할 수 없는 부서입니다."),
    ROLE_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "USR_005", "지정할 수 없는 권한그룹이 포함되어 있습니다."),
    EXPORT_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "USR_006", "다운로드 가능한 건수를 초과했습니다. 검색 조건을 좁혀 주세요."),
    EMPLOYEE_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "USR_008", "연결할 수 없는 직원입니다."),
    EMPLOYEE_ALREADY_LINKED(HttpStatus.CONFLICT, "USR_009", "이미 다른 사용자 계정에 연결된 직원입니다."),
    MANAGEMENT_NUMBER_DUPLICATED(HttpStatus.CONFLICT, "USR_010", "이미 사용 중인 외부 계정 관리번호입니다."),
    SELF_LOCKOUT(HttpStatus.CONFLICT, "USR_007", "본인 계정의 관리자 권한을 해제하거나 미사용으로 변경할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
