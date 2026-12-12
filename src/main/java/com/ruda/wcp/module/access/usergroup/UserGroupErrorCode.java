package com.ruda.wcp.module.access.usergroup;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.UserGroupErrorCode
 * 프로그램 목적: 사용자그룹 관리 업무 오류를 코드(UG_xxx)·HTTP 상태·메시지로 정의한다.
 *  - 업무 설명: 접두어 UG. 공통 오류·낙관적 잠금 충돌(COM_409)은 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum UserGroupErrorCode implements ErrorCode {

    GROUP_NOT_FOUND(HttpStatus.NOT_FOUND, "UG_001", "사용자그룹을 찾을 수 없습니다."),
    GROUP_CODE_DUPLICATED(HttpStatus.CONFLICT, "UG_002", "이미 등록된 그룹 코드입니다."),
    INVALID_PARENT(HttpStatus.BAD_REQUEST, "UG_003", "상위 그룹이 올바르지 않습니다."),
    INVALID_VALID_PERIOD(HttpStatus.BAD_REQUEST, "UG_004", "적용 종료일은 시작일보다 빠를 수 없습니다."),
    GROUP_INACTIVE(HttpStatus.CONFLICT, "UG_005", "사용 중지된 그룹에는 구성원·권한을 추가할 수 없습니다."),
    AUTH_GROUP_NOT_AVAILABLE(HttpStatus.CONFLICT, "UG_006", "연계할 수 없는 권한그룹입니다."),
    AUTH_ALREADY_LINKED(HttpStatus.CONFLICT, "UG_007", "이미 연계된 권한그룹입니다.");

    private final HttpStatus status;
    private final String code;
    // [주의] 화면에 그대로 노출되므로 내부 정보(SQL·테이블명·입력값)를 넣지 않는다
    private final String message;
}
