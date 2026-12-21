package com.ruda.wcp.module.access.role;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum RoleErrorCode implements ErrorCode {

    ROLE_NOT_FOUND(HttpStatus.NOT_FOUND, "AUT_001", "권한그룹을 찾을 수 없습니다."),
    ROLE_DUPLICATED(HttpStatus.CONFLICT, "AUT_002", "이미 사용 중인 권한그룹 코드입니다."),
    ROLE_IN_USE(HttpStatus.CONFLICT, "AUT_003", "사용자 또는 그룹에 할당된 권한그룹은 삭제할 수 없습니다."),
    MENU_NOT_FOUND(HttpStatus.BAD_REQUEST, "AUT_004", "사용할 수 없는 메뉴가 권한 목록에 포함되어 있습니다."),
    ROLE_PROTECTED(HttpStatus.CONFLICT, "AUT_005", "최고관리자 권한그룹은 코드 변경 또는 미사용으로 설정할 수 없습니다."),
    ROLE_CODE_IMMUTABLE(HttpStatus.CONFLICT, "AUT_006", "등록된 권한그룹 코드는 변경할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
