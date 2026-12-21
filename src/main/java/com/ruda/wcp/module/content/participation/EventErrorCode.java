package com.ruda.wcp.module.content.participation;

import org.springframework.http.HttpStatus;
import com.ruda.wcp.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum EventErrorCode implements ErrorCode {
    NOT_FOUND(HttpStatus.NOT_FOUND, "EVT_001", "행사를 찾을 수 없습니다."),
    NOT_OPEN(HttpStatus.CONFLICT, "EVT_002", "행사 신청 기간이 아닙니다."),
    NOT_ELIGIBLE(HttpStatus.FORBIDDEN, "EVT_003", "이 행사의 신청 대상이 아닙니다."),
    DUPLICATE(HttpStatus.CONFLICT, "EVT_004", "이미 신청한 행사입니다."),
    FULL(HttpStatus.CONFLICT, "EVT_005", "행사 정원 또는 대기 정원이 마감되었습니다."),
    CANCEL_DEADLINE(HttpStatus.CONFLICT, "EVT_006", "신청 취소 기한이 지났습니다."),
    INVALID_OPTION(HttpStatus.BAD_REQUEST, "EVT_007", "신청 항목을 확인해 주세요."),
    NOT_APPLIED(HttpStatus.NOT_FOUND, "EVT_008", "신청 내역을 찾을 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
