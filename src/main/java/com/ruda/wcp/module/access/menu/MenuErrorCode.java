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
    REORDER_MISMATCH(HttpStatus.BAD_REQUEST, "MNU_005", "순서 변경 대상이 현재 하위 메뉴 목록과 다릅니다. 다시 조회해 주세요."),
    MENU_CODE_IMMUTABLE(HttpStatus.CONFLICT, "MNU_006", "등록된 메뉴 코드는 변경할 수 없습니다."),
    ROOT_MUST_BE_GROUP(HttpStatus.BAD_REQUEST, "MNU_007", "최상위 메뉴는 분류 메뉴여야 합니다."),
    SYS_LOCKED(HttpStatus.CONFLICT, "MNU_008", "시스템 메뉴는 잠금을 해제한 뒤에만 삭제·미사용·이동할 수 있습니다."),
    REASON_REQUIRED(HttpStatus.BAD_REQUEST, "MNU_009", "변경 사유를 2~200자로 입력해 주세요."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "MNU_010", "다른 사용자가 먼저 수정했습니다. 다시 조회해 주세요."),
    PAGE_TARGET_REQUIRED(HttpStatus.BAD_REQUEST, "MNU_011", "화면연결형 메뉴는 연결 프로그램 또는 화면 URL이 필요합니다."),
    LINK_URL_INVALID(HttpStatus.BAD_REQUEST, "MNU_012", "링크 URL은 https:// 로 시작하는 외부 주소만 사용할 수 있습니다."),
    PROGRAM_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "MNU_013", "연결할 수 없는 프로그램입니다(같은 시스템의 화면 프로그램만 가능)."),
    TYPE_CHANGE_NOT_ALLOWED(HttpStatus.CONFLICT, "MNU_014", "하위 메뉴가 있는 메뉴는 폴더형만 가능합니다."),
    SYSTEM_MISMATCH(HttpStatus.BAD_REQUEST, "MNU_015", "요청한 시스템과 메뉴의 시스템이 다릅니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
