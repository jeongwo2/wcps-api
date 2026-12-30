package com.ruda.wcp.integration.publicdata.dto;

import java.math.BigDecimal;
import java.util.Map;

/** 환율 저장 값. */
public final class ExchangeRateDto {

    private ExchangeRateDto() {
    }

    /** rates: 통화별 매매기준율, diff: 직전 고시일 대비. */
    public record Payload(Map<String, BigDecimal> rates, Map<String, BigDecimal> diff) {
    }
}
