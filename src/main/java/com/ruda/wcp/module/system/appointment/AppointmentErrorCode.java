package com.ruda.wcp.module.system.appointment;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.AppointmentErrorCode
 * 프로그램 목적: 인사발령 관리(UOM_APPT_MGT) 업무 오류 코드 (APT_xxx). BusinessException 과 함께 사용한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Getter // ErrorCode 인터페이스의 getStatus/getCode/getMessage 구현
@RequiredArgsConstructor
public enum AppointmentErrorCode implements ErrorCode {

    NOT_FOUND(HttpStatus.NOT_FOUND, "APT_001", "발령을 찾을 수 없습니다."),
    USER_NOT_FOUND(HttpStatus.NOT_FOUND, "APT_002", "대상 사용자를 찾을 수 없습니다."),
    USER_RETIRED(HttpStatus.CONFLICT, "APT_003", "퇴사했거나 사용 중지된 사용자는 발령할 수 없습니다."),
    TYPE_NOT_ALLOWED(HttpStatus.CONFLICT, "APT_004", "현재 재직 상태에서는 선택한 발령 유형을 낼 수 없습니다."),
    FIELD_REQUIRED(HttpStatus.BAD_REQUEST, "APT_005", "발령 유형에 필요한 항목이 입력되지 않았습니다."),
    DEPT_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "APT_006", "사용 중인 부서가 아닙니다."),
    CODE_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "APT_007", "사용할 수 없는 직급 또는 직책 코드입니다."),
    SAME_AS_MAIN_DEPT(HttpStatus.CONFLICT, "APT_008", "원소속 부서와 같은 부서로는 겸직할 수 없습니다."),
    CONC_OVERLAP(HttpStatus.CONFLICT, "APT_009", "겸직 기간이 기존 겸직과 겹칩니다."),
    RESERVED_DUPLICATE(HttpStatus.CONFLICT, "APT_010", "같은 날 적용 예정인 발령이 있습니다."),
    ALREADY_PROCESSED(HttpStatus.CONFLICT, "APT_011", "이미 반영되었거나 취소된 발령입니다. 정정 발령을 등록해 주세요."),
    HR_LOCKED(HttpStatus.CONFLICT, "APT_012", "인사 연동으로 받은 발령은 수정하거나 취소할 수 없습니다."),
    BACKDATE_LIMIT(HttpStatus.FORBIDDEN, "APT_013", "소급 가능 기간을 지난 날짜로는 발령할 수 없습니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "APT_014", "다른 사용자가 먼저 수정했습니다. 다시 조회해 주세요."),
    CONC_NOT_FOUND(HttpStatus.NOT_FOUND, "APT_015", "해제할 겸직을 찾을 수 없습니다."),
    CONC_END_INVALID(HttpStatus.BAD_REQUEST, "APT_016", "겸직 종료예정일은 적용일 이후여야 합니다."),
    EMPLOYEE_ONLY(HttpStatus.CONFLICT, "APT_017", "휴직·복직은 직원 계정에만 낼 수 있습니다."),
    NO_CHANGE(HttpStatus.CONFLICT, "APT_018", "현재 값과 같아 변경할 내용이 없습니다."),
    PERIOD_INVALID(HttpStatus.BAD_REQUEST, "APT_019", "조회 기간은 시작일이 종료일보다 늦을 수 없고 최대 1년입니다."),
    APPLY_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "APT_020", "발령을 반영하지 못했습니다. 다시 시도해 주세요."),
    EXPORT_LIMIT_EXCEEDED(HttpStatus.BAD_REQUEST, "APT_021", "엑셀로 내려받을 수 있는 건수를 초과했습니다. 조회 조건을 좁혀 주세요."),
    WARN_MANAGER_VACANT(HttpStatus.OK, "APT_W001", "원부서 부서장이 공석이 됩니다.");

    private final HttpStatus status;
    private final String code;
    // [주의] 화면에 그대로 노출되므로 SQL·테이블명·입력값 같은 내부 정보를 넣지 않는다
    private final String message;
}
