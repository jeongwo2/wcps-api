package com.ruda.wcp.global.openapi;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 오늘의 정보 업무 오류 코드. */
@Getter
@RequiredArgsConstructor
public enum InfoErrorCode implements ErrorCode {
    SOURCE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "INFO_503", "정보를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
