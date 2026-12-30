package com.ruda.wcp.integration.publicdata.dto;

import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** 공공데이터 연계 공통 응답: 정보 카드, 사업자 확인 결과. */
public final class PublicDataDto {

    private PublicDataDto() {
    }

    /** status: OK, DELAYED(수집이 늦음), EMPTY(값 없음), ERROR(실패만 있음). body 는 원천별로 다르다. */
    public record Card(String code, String status, LocalDateTime baseAt, String source, JsonNode body) {
    }

    /**
     * 사업자 진위확인·상태조회 결과(거래처 화면). matched: 번호·개업일·대표자 일치(상태조회만 했으면 null),
     * status_code: 01 계속, 02 휴업, 03 폐업, 빈 값은 국세청에 없는 번호.
     */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BizResult(Boolean matched, String statusCode, String status, String taxType) {
    }
}
