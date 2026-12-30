package com.ruda.wcp.module.portal.info.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** 오늘의 정보 응답 (설계서 DASH_HomeDashboard 4.2). */
public final class PortalInfoDtos {

    private PortalInfoDtos() {
    }

    /** 미세먼지 원천 값과 등급 글자. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Air(String station, String pm10, String pm25, Integer pm10Value, Integer pm25Value, LocalDateTime dataTime) {
    }

    /**
     * 기준 사업장의 날씨. status 가 DELAYED 면 마지막으로 받은 값과 그 기준 시각(base_at)이다.
     * 최저·최고·강수확률·하늘은 단기예보 수집기가 없어 null 이다.
     */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Weather(String status, String site, String sky, BigDecimal temp, BigDecimal tempMin, BigDecimal tempMax,
            Integer pop, Integer humidity, BigDecimal wind, Air air, LocalDateTime baseAt, String source) {
    }

    /** 통화 1개의 매매기준율. diff 는 직전 고시일 대비(없으면 null). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Rate(String curUnit, BigDecimal dealBasR, BigDecimal diff) {
    }

    /** 환율 목록. notice_at 은 고시일(원천이 시각·회차를 주지 않는다). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Rates(String status, LocalDateTime noticeAt, List<Rate> items, String source) {
    }

    /** 외부 검색 결과 1건. link 는 http(s) 만. */
    public record SearchItem(String title, String link) {
    }
}
