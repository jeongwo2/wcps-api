package com.ruda.wcp.module.access.menuauth;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menuauth.MenuAuthErrorCode
 * 프로그램 목적: 메뉴권한 관리(AMM_MENU_AUTH) 업무 오류 코드 (MAU_xxx)
 * 변경이력: 2026.12.14  WCPS    최초작성 (설계서의 ROLE-Exxx 대신 모듈별 XXX_nnn 체계를 따른다)
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum MenuAuthErrorCode implements ErrorCode {

    READ_REQUIRED(HttpStatus.BAD_REQUEST, "MAU_001", "조회 권한 없이 등록·수정·삭제·엑셀 권한을 줄 수 없습니다."),
    UNSUPPORTED_ACTION(HttpStatus.BAD_REQUEST, "MAU_002", "해당 메뉴가 지원하지 않는 행위입니다."),
    PARENT_REQUIRED(HttpStatus.BAD_REQUEST, "MAU_003", "하위 메뉴를 허용하려면 상위 메뉴의 조회 권한이 필요합니다."),
    CHILD_GRANTED(HttpStatus.BAD_REQUEST, "MAU_004", "하위 메뉴에 권한이 남아 있어 상위 메뉴 조회를 해제할 수 없습니다."),
    REASON_REQUIRED(HttpStatus.BAD_REQUEST, "MAU_005", "엑셀 권한을 새로 줄 때는 변경 사유(5~200자)가 필요합니다."),
    SYS_ROLE_LOCKED(HttpStatus.CONFLICT, "MAU_006", "기본 역할은 잠금 해제 사유(10~200자) 없이 변경할 수 없습니다."),
    ROLE_DISABLED(HttpStatus.CONFLICT, "MAU_007", "사용 중지된 역할은 변경할 수 없습니다."),
    RESET_CONFIRM_MISMATCH(HttpStatus.BAD_REQUEST, "MAU_008", "확인 역할코드가 대상 역할코드와 일치하지 않습니다."),
    SIZE_EXCEEDED(HttpStatus.BAD_REQUEST, "MAU_009", "한 번에 500건까지 저장할 수 있습니다."),
    MENU_NOT_IN_SYSTEM(HttpStatus.BAD_REQUEST, "MAU_010", "역할의 시스템에 없는 메뉴가 포함되어 있습니다."),
    SYS_ROLE_RESET_FORBIDDEN(HttpStatus.CONFLICT, "MAU_011", "기본 역할은 전체초기화할 수 없습니다."),
    BASE_DATE_OUT_OF_RANGE(HttpStatus.BAD_REQUEST, "MAU_012", "기준일은 오늘 기준 앞뒤 1년 이내여야 합니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
