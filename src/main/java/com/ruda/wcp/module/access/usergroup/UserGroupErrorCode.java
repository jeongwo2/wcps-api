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
    AUTH_ALREADY_LINKED(HttpStatus.CONFLICT, "UG_007", "이미 연계된 권한그룹입니다."),
    PROTECTED_ROLE(HttpStatus.CONFLICT, "UG_008", "시스템 관리자 역할은 그룹에 연결할 수 없습니다. 사용자에게 직접 할당해 주세요."),
    EXPIRED_REACTIVATION(HttpStatus.BAD_REQUEST, "UG_009", "그룹 종료일이 만료되어 사용으로 전환할 수 없습니다. 기간을 먼저 연장해 주세요."),
    MEMBER_OVERLAP(HttpStatus.CONFLICT, "UG_010", "같은 기간에 이미 이 그룹의 구성원인 사용자가 있습니다."),
    ORG_LOCKED(HttpStatus.CONFLICT, "UG_011", "인사연동 그룹은 구성원을 직접 추가·수정·제외할 수 없습니다."),
    TYPE_CHANGE_NOT_ALLOWED(HttpStatus.CONFLICT, "UG_012", "구성원이 있는 그룹은 유형을 바꿀 수 없습니다."),
    IN_USE(HttpStatus.CONFLICT, "UG_013", "구성원 또는 연결 역할이 남아 있어 삭제할 수 없습니다. 사용 중지를 권장합니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "UG_014", "다른 사용자가 먼저 수정했습니다. 다시 조회해 주세요."),
    SYNC_RULE_INVALID(HttpStatus.BAD_REQUEST, "UG_015", "인사연동 그룹은 편입규칙(부서 1~20개)이 필요합니다."),
    GROUP_PERIOD_REQUIRED(HttpStatus.BAD_REQUEST, "UG_016", "수동지정 그룹은 그룹 시작일이 필요합니다."),
    MEMBER_PERIOD_INVALID(HttpStatus.BAD_REQUEST, "UG_017", "편입기간이 올바르지 않거나 그룹기간을 벗어났습니다."),
    MEMBER_NOT_FOUND(HttpStatus.NOT_FOUND, "UG_018", "구성원을 찾을 수 없습니다."),
    CODE_REQUIRED(HttpStatus.BAD_REQUEST, "UG_019", "그룹코드를 입력해 주세요."),
    NOT_ORG_GROUP(HttpStatus.CONFLICT, "UG_020", "인사연동 그룹만 동기화할 수 있습니다."),
    EXPORT_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "UG_021", "엑셀 다운로드 건수가 상한을 넘었습니다. 조회 조건을 좁혀 주세요.");

    private final HttpStatus status;
    private final String code;
    // [주의] 화면에 그대로 노출되므로 내부 정보(SQL·테이블명·입력값)를 넣지 않는다
    private final String message;
}
