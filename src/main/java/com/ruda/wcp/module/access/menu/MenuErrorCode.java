package com.ruda.wcp.module.access.menu;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 메뉴 관리 업무 오류 코드 (MNU_xxx).
 * 대상 없음(COM_404)·버전 충돌(COM_409)은 공통 CommonErrorCode 를 재사용한다.
 */
@Getter
@RequiredArgsConstructor
public enum MenuErrorCode implements ErrorCode {

    MENU_CODE_DUPLICATED(HttpStatus.CONFLICT, "MNU_001", "이미 사용 중인 메뉴 코드입니다."),
    INVALID_PARENT(HttpStatus.BAD_REQUEST, "MNU_002", "상위 메뉴로 지정할 수 없는 메뉴입니다."),
    HAS_CHILDREN(HttpStatus.CONFLICT, "MNU_003", "하위 메뉴가 있어 삭제할 수 없습니다."),
    IN_USE(HttpStatus.CONFLICT, "MNU_004", "권한 또는 프로그램에 연결된 메뉴라 삭제할 수 없습니다."),
    REORDER_MISMATCH(HttpStatus.BAD_REQUEST, "MNU_005", "순서 변경 대상이 현재 하위 메뉴 목록과 다릅니다. 다시 조회해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
