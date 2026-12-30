package com.ruda.wcp.global.openapi;

import java.io.IOException;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.openapi.OpenApiException;

/** 수집기 공통 JSON 읽기·쓰기. 해석 실패는 원문 없이 OpenApiException 으로 바꾼다. */
public final class CollectorJson {

    private CollectorJson() {
    }

    public static JsonNode read(ObjectMapper json, byte[] body) {
        try {
            return json.readTree(body);
        } catch (IOException e) {
            throw new OpenApiException("응답 해석 실패");
        }
    }

    public static String write(ObjectMapper json, Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new OpenApiException("저장 값 생성 실패");
        }
    }
}
