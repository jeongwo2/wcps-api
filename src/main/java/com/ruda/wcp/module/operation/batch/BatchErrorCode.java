package com.ruda.wcp.module.operation.batch;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.BatchErrorCode
 * 프로그램 목적: 배치·스케줄 관리 업무 오류 코드
 *  - 업무 설명: 접두어 BAT. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum BatchErrorCode implements ErrorCode {

    JOB_NOT_FOUND(HttpStatus.NOT_FOUND, "BAT_001", "배치 작업을 찾을 수 없습니다."),
    JOB_DUPLICATED(HttpStatus.CONFLICT, "BAT_002", "이미 등록된 작업명입니다."),
    JOB_NOT_RUNNABLE(HttpStatus.CONFLICT, "BAT_003", "사용 중인 배치 작업만 실행을 요청할 수 있습니다."),
    JOB_NOT_IMPLEMENTED(HttpStatus.CONFLICT, "BAT_004", "실행 로직이 연결되지 않은 배치 작업입니다."),
    JOB_ALREADY_RUNNING(HttpStatus.CONFLICT, "BAT_005", "이미 실행 중이거나 처리 대기 중인 배치 작업입니다."),
    JOB_NOT_DELETABLE(HttpStatus.CONFLICT, "BAT_006", "미사용 배치 작업만 삭제할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
