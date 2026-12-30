package com.ruda.wcp.module.system.organization;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 겸직·부서 책임자 지정 오류 코드. 화면이 쓰던 코드 값(ADP_001~006)을 그대로 유지한다. */
@Getter
@RequiredArgsConstructor
public enum OrgAssignmentErrorCode implements ErrorCode {
    USER_NOT_FOUND(HttpStatus.BAD_REQUEST, "ADP_001", "사용 중인 사용자를 찾을 수 없습니다."),
    DEPT_NOT_FOUND(HttpStatus.BAD_REQUEST, "ADP_002", "사용 중인 부서를 찾을 수 없습니다."),
    INVALID_PERIOD(HttpStatus.BAD_REQUEST, "ADP_003", "기간을 확인해 주세요. 종료일은 시작일보다 빠를 수 없습니다."),
    ASSIGNMENT_DUPLICATED(HttpStatus.CONFLICT, "ADP_004", "같은 사용자·부서에 기간이 겹치는 지정이 이미 있습니다."),
    HEAD_DUPLICATED(HttpStatus.CONFLICT, "ADP_005", "해당 부서에 같은 기간의 부서장이 이미 지정되어 있습니다."),
    ASSIGNMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "ADP_006", "지정 정보를 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
