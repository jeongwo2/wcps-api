package com.ruda.wcp.integration.publicdata.dto;


/** 경제통계 저장 값. */
public final class EconomicStatDto {

    private EconomicStatDto() {
    }

    /** 지표 1개: 이름, 값, 단위, 주기. */
    public record Item(String name, String value, String unit, String cycle) {
    }
}
