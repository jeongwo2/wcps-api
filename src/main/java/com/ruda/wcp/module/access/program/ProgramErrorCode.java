package com.ruda.wcp.module.access.program;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.ProgramErrorCode
 * 프로그램 목적: 프로그램·API 관리와 권한그룹별 API 호출 설정 업무 오류 코드
 *  - 업무 설명: 접두어 PRG. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum ProgramErrorCode implements ErrorCode {

    PROGRAM_NOT_FOUND(HttpStatus.NOT_FOUND, "PRG_001", "프로그램·API 를 찾을 수 없습니다."),
    PROGRAM_DUPLICATED(HttpStatus.CONFLICT, "PRG_002", "이미 등록된 API 코드입니다."),
    PROGRAM_INVALID_PATH(HttpStatus.BAD_REQUEST, "PRG_003", "경로는 / 로 시작해야 하며 .. 또는 // 를 사용할 수 없습니다."),
    MENU_NOT_FOUND(HttpStatus.BAD_REQUEST, "PRG_004", "존재하지 않는 메뉴 코드입니다."),
    ROLE_NOT_FOUND(HttpStatus.NOT_FOUND, "PRG_005", "권한그룹을 찾을 수 없습니다."),
    PERMISSION_TARGET_INVALID(HttpStatus.BAD_REQUEST, "PRG_006", "존재하지 않거나 사용하지 않는 API 가 포함되어 있습니다."),
    PROGRAM_IN_USE(HttpStatus.CONFLICT, "PRG_007", "메뉴 또는 역할에서 사용하는 프로그램은 삭제할 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
