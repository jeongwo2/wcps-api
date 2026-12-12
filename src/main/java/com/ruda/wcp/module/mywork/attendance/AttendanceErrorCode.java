package com.ruda.wcp.module.mywork.attendance;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 출퇴근 등록 업무 오류 코드 (ATD_001 ~ ATD_003). GlobalExceptionHandler 가 응답으로 변환한다. */
@Getter
@RequiredArgsConstructor
public enum AttendanceErrorCode implements ErrorCode {
    ALREADY_CHECKED_IN(HttpStatus.CONFLICT, "ATD_001", "오늘은 이미 출근을 등록했습니다."),
    NOT_CHECKED_IN(HttpStatus.CONFLICT, "ATD_002", "출근을 먼저 등록해 주세요."),
    ALREADY_CHECKED_OUT(HttpStatus.CONFLICT, "ATD_003", "오늘은 이미 퇴근을 등록했습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
