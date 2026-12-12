package com.ruda.wcp.module.adminportal;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 관리자 포털 보강 업무 오류 코드 (ADP_001 ~ ADP_012). GlobalExceptionHandler 가 응답으로 변환한다. */
@Getter
@RequiredArgsConstructor
public enum AdminPortalErrorCode implements ErrorCode {
    USER_NOT_FOUND(HttpStatus.BAD_REQUEST, "ADP_001", "사용 중인 사용자를 찾을 수 없습니다."),
    DEPT_NOT_FOUND(HttpStatus.BAD_REQUEST, "ADP_002", "사용 중인 부서를 찾을 수 없습니다."),
    INVALID_PERIOD(HttpStatus.BAD_REQUEST, "ADP_003", "기간을 확인해 주세요. 종료일은 시작일보다 빠를 수 없습니다."),
    ASSIGNMENT_DUPLICATED(HttpStatus.CONFLICT, "ADP_004", "같은 사용자·부서에 기간이 겹치는 지정이 이미 있습니다."),
    HEAD_DUPLICATED(HttpStatus.CONFLICT, "ADP_005", "해당 부서에 같은 기간의 부서장이 이미 지정되어 있습니다."),
    ASSIGNMENT_NOT_FOUND(HttpStatus.NOT_FOUND, "ADP_006", "지정 정보를 찾을 수 없습니다."),
    CONTENT_NOT_FOUND(HttpStatus.NOT_FOUND, "ADP_007", "대상을 찾을 수 없습니다."),
    INQUIRY_NOT_ANSWERABLE(HttpStatus.CONFLICT, "ADP_008", "답변할 수 없는 상태의 문의입니다. 취소된 문의는 처리할 수 없습니다."),
    INQUIRY_STATUS_INVALID(HttpStatus.CONFLICT, "ADP_009", "현재 상태에서는 요청한 처리 상태로 바꿀 수 없습니다."),
    RUN_NOT_RETRYABLE(HttpStatus.CONFLICT, "ADP_010", "재처리할 수 없는 실행 이력입니다. 실패(FAILED) 건이며 아직 재처리를 요청하지 않아야 합니다."),
    FILE_ALREADY_DELETED(HttpStatus.CONFLICT, "ADP_011", "이미 삭제된 파일입니다."),
    LINK_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "ADP_012", "이동 주소는 앱 내부 경로(/로 시작) 또는 https 주소만 사용할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
