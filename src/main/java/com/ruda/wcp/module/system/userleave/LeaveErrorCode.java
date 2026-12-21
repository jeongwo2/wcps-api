package com.ruda.wcp.module.system.userleave;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.LeaveErrorCode
 * 프로그램 목적: 휴직·퇴사 업무 오류 코드
 *  - 업무 설명: 접두어 LVE. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum LeaveErrorCode implements ErrorCode {

    LEAVE_NOT_FOUND(HttpStatus.NOT_FOUND, "LVE_001", "신청 내역을 찾을 수 없습니다."),
    LEAVE_USER_NOT_FOUND(HttpStatus.NOT_FOUND, "LVE_002", "대상 사원을 찾을 수 없습니다."),
    LEAVE_INVALID_TYPE(HttpStatus.BAD_REQUEST, "LVE_003", "신청 구분이 올바르지 않습니다."),
    LEAVE_INVALID_USER_STATUS(HttpStatus.CONFLICT, "LVE_004", "현재 사원 상태에서는 해당 신청을 처리할 수 없습니다."),
    LEAVE_PERIOD_REQUIRED(HttpStatus.BAD_REQUEST, "LVE_005", "휴직은 종료 예정일을 입력해야 합니다."),
    LEAVE_INVALID_PERIOD(HttpStatus.BAD_REQUEST, "LVE_006", "종료 예정일은 시작일보다 빠를 수 없습니다."),
    LEAVE_PENDING_EXISTS(HttpStatus.CONFLICT, "LVE_007", "처리 대기 중인 신청이 이미 있습니다."),
    LEAVE_NOT_PENDING(HttpStatus.CONFLICT, "LVE_008", "신청 상태의 건만 처리할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
