package com.ruda.wcp.integration.publicdata.dto;

import java.math.BigDecimal;

/** 유가 저장 값. */
public final class FuelPriceDto {

    private FuelPriceDto() {
    }

    /** 유종 1개: 제품코드, 이름, 전국 평균가(원/L), 전일 대비. */
    public record Item(String code, String name, BigDecimal price, BigDecimal diff) {
    }
}
