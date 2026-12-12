package com.ruda.wcp.module.mywork.leave;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 휴가(연차·반차) 신청 업무 오류 코드 (LRQ_001 ~ LRQ_007). */
@Getter
@RequiredArgsConstructor
public enum LeaveRequestErrorCode implements ErrorCode {
    INVALID_PERIOD(HttpStatus.BAD_REQUEST, "LRQ_001", "신청 기간을 확인해 주세요. 같은 연도의 근무일이 포함되어야 합니다."),
    INSUFFICIENT_BALANCE(HttpStatus.CONFLICT, "LRQ_002", "남은 연차가 부족합니다."),
    PERIOD_OVERLAPPED(HttpStatus.CONFLICT, "LRQ_003", "이미 신청한 휴가와 기간이 겹칩니다."),
    REQUEST_NOT_FOUND(HttpStatus.NOT_FOUND, "LRQ_004", "휴가 신청을 찾을 수 없습니다."),
    NOT_CANCELABLE(HttpStatus.CONFLICT, "LRQ_005", "취소할 수 없는 상태입니다. 승인된 휴가는 시작 전까지만 취소할 수 있습니다."),
    NOT_DECIDABLE(HttpStatus.CONFLICT, "LRQ_006", "처리할 수 없는 상태입니다. 이미 처리되었거나 취소된 신청입니다."),
    REJECT_COMMENT_REQUIRED(HttpStatus.BAD_REQUEST, "LRQ_007", "반려 사유를 입력해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
