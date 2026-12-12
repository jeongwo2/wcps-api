package com.ruda.wcp.module.system.organization;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 조직·부서 업무 오류 코드 (DEPT_xxx).
 * 대상 없음(COM_404)·버전 충돌(COM_409)은 공통 CommonErrorCode 를 재사용한다.
 */
@Getter
@RequiredArgsConstructor
public enum DepartmentErrorCode implements ErrorCode {

    DEPARTMENT_CODE_DUPLICATED(HttpStatus.CONFLICT, "DEPT_001", "이미 사용 중인 부서 코드입니다."),
    DEPARTMENT_HAS_CHILDREN(HttpStatus.CONFLICT, "DEPT_002", "하위 부서가 있어 처리할 수 없습니다."),
    DEPARTMENT_HAS_USERS(HttpStatus.CONFLICT, "DEPT_003", "소속 인원 또는 겸직·보직이 남아 있습니다. 먼저 인원 이동 및 보직 해제 후 사용 중지해 주세요."),
    HR_DEPARTMENT_LOCKED(HttpStatus.CONFLICT, "DEPT_006", "HR 연동 부서의 기준정보는 원천 인사 시스템에서 변경해 주세요."),
    INVALID_HEAD(HttpStatus.BAD_REQUEST, "DEPT_007", "부서장은 현재 원소속 또는 유효한 겸직 인원 중 사용 가능한 계정으로 지정해 주세요."),
    HEAD_SCHEDULE_EXISTS(HttpStatus.CONFLICT, "DEPT_008", "예약된 부서장 지정이 있습니다. 예약 내역을 먼저 조정한 뒤 현재 부서장을 변경해 주세요."),
    DEPARTMENT_CODE_IMMUTABLE(HttpStatus.BAD_REQUEST, "DEPT_009", "부서코드는 등록 후 변경할 수 없습니다."),
    DEPARTMENT_CYCLE_DETECTED(HttpStatus.BAD_REQUEST, "DEPT_004", "자기 자신이나 하위 부서를 상위 부서로 지정할 수 없습니다."),
    PARENT_DEPARTMENT_NOT_AVAILABLE(HttpStatus.BAD_REQUEST, "DEPT_005", "상위 부서가 없거나 사용 중이 아닙니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
