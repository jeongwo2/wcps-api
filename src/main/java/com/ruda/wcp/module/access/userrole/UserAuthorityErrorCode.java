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
    INVALID_CHANGE_REQUEST(HttpStatus.BAD_REQUEST, "UAU_005", "변경 요청 값이 올바르지 않습니다."),
    ACCOUNT_NOT_ACTIVE(HttpStatus.CONFLICT, "UAU_006", "정상 계정에만 권한을 부여할 수 있습니다."),
    SELF_GRANT_FORBIDDEN(HttpStatus.CONFLICT, "UAU_007", "본인 계정에는 개인 예외 권한을 부여·연장할 수 없습니다."),
    PERIOD_INVALID(HttpStatus.BAD_REQUEST, "UAU_008", "시작일은 오늘 이후, 종료일은 시작일 이후이며 최대 1년까지 지정할 수 있습니다."),
    ACCOUNT_EXPIRY_EXCEEDED(HttpStatus.BAD_REQUEST, "UAU_009", "종료일은 계정 만료일 이전이어야 합니다."),
    INHERITED_ROLE(HttpStatus.CONFLICT, "UAU_010", "그룹으로 이미 받은 역할은 개인 예외로 추가하거나 회수할 수 없습니다."),
    PERIOD_OVERLAP(HttpStatus.CONFLICT, "UAU_011", "같은 역할이 겹치는 기간에 이미 부여되어 있습니다. 연장을 사용하세요."),
    ALREADY_ENDED(HttpStatus.CONFLICT, "UAU_012", "이미 종료된 권한은 연장·회수할 수 없습니다."),
    REASON_REQUIRED(HttpStatus.BAD_REQUEST, "UAU_013", "사유는 5자 이상 500자 이하로 입력해야 합니다."),
    BASE_DATE_OUT_OF_RANGE(HttpStatus.BAD_REQUEST, "UAU_014", "기준일은 오늘 기준 앞뒤 1년 이내여야 합니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
