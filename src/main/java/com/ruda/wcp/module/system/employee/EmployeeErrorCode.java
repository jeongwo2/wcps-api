package com.ruda.wcp.module.system.employee;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 사원 관리 업무 오류 코드 (EMP_xxx). */
@Getter
@RequiredArgsConstructor
public enum EmployeeErrorCode implements ErrorCode {

    EMPLOYEE_NOT_FOUND(HttpStatus.NOT_FOUND, "EMP_001", "사원 정보를 찾을 수 없습니다."),
    EMPLOYEE_NO_DUPLICATED(HttpStatus.CONFLICT, "EMP_002", "이미 등록된 사번입니다."),
    EMPLOYEE_CARD_NO_DUPLICATED(HttpStatus.CONFLICT, "EMP_003", "이미 등록된 인사카드번호입니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "EMP_004", "다른 사용자가 먼저 변경했습니다. 다시 조회한 뒤 처리해 주세요."),
    DEPARTMENT_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "EMP_005", "사용할 수 없는 부서입니다."),
    EXPORT_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "EMP_006", "다운로드 가능한 건수를 초과했습니다. 검색 조건을 좁혀 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
