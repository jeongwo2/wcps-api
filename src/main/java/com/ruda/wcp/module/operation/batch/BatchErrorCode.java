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
    JOB_NOT_DELETABLE(HttpStatus.CONFLICT, "BAT_006", "미사용 배치 작업만 삭제할 수 있습니다."),
    // 배치스케줄 관리(OAM_BATCH_MGT) 추가분
    INVALID_CRON(HttpStatus.BAD_REQUEST, "BAT_007", "Cron 식은 초 분 시 일 월 요일 6자리로 입력해 주세요."),
    CRON_TOO_FREQUENT(HttpStatus.BAD_REQUEST, "BAT_008", "실행 간격은 5분 이상이어야 합니다."),
    INVALID_PARAM(HttpStatus.BAD_REQUEST, "BAT_009", "실행 파라미터가 올바르지 않습니다."),
    JOB_NOT_REGISTERED(HttpStatus.UNPROCESSABLE_ENTITY, "BAT_010", "이 작업의 실행 프로그램이 서버에 없습니다."),
    RUN_NOT_FOUND(HttpStatus.NOT_FOUND, "BAT_011", "배치 실행 이력을 찾을 수 없습니다."),
    NOT_RESTARTABLE(HttpStatus.CONFLICT, "BAT_012", "재실행할 수 없는 실행입니다. 실패한 마지막 실행만 재실행할 수 있습니다."),
    INVALID_PARAM_SCHEMA(HttpStatus.BAD_REQUEST, "BAT_013", "허용 파라미터 정의가 올바르지 않습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
