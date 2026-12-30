package com.ruda.wcp.global.openapi;

/** 외부 호출·응답 검증 실패. 메시지는 로그용이며 인증키·URL 을 담지 않는다. */
public class OpenApiException extends RuntimeException {

    public OpenApiException(String message) {
        super(message);
    }
}
