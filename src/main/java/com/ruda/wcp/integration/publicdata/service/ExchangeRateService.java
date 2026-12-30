package com.ruda.wcp.integration.publicdata.service;

import com.ruda.wcp.integration.publicdata.dto.ExchangeRateDto;
import com.ruda.wcp.global.openapi.CollectorJson;
import com.ruda.wcp.global.openapi.InfoCollector;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.openapi.OpenApiClient;
import com.ruda.wcp.global.openapi.OpenApiException;
import com.ruda.wcp.global.openapi.OpenApiProperties;

import lombok.RequiredArgsConstructor;

/** 한국수출입은행 환율(AP01). 비영업일·고시 전에는 빈 배열이므로 최대 14일 거슬러 최신 고시일과 직전 고시일을 찾는다. */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class ExchangeRateService implements InfoCollector {

    private static final Set<String> CURRENCIES = Set.of("USD", "JPY(100)", "EUR", "CNH");
    private static final int LOOKBACK_DAYS = 14;

    private final OpenApiClient client;
    private final OpenApiProperties props;
    private final ObjectMapper json;

    @Override
    public String source() {
        return "exim";
    }

    @Override
    public String code() {
        return "FX";
    }

    @Override
    public Snapshot collect() {
        LocalDate latestDay = null;
        Map<String, BigDecimal> latest = null;
        LocalDate day = DateTimeUtils.today();
        for (int back = 0; back < LOOKBACK_DAYS; back++, day = day.minusDays(1)) {
            Map<String, BigDecimal> rates = fetch(day);
            if (rates.isEmpty()) {
                continue;
            }
            if (latest != null) {
                return snapshot(latestDay, latest, rates);
            }
            latest = rates;
            latestDay = day;
        }
        if (latest == null) {
            throw new OpenApiException("최근 14일 고시 없음");
        }
        return snapshot(latestDay, latest, Map.of());
    }

    /** 전일 대비는 직전 고시일 값과의 차이다. 직전 값이 없으면 넣지 않는다. */
    private Snapshot snapshot(LocalDate day, Map<String, BigDecimal> rates, Map<String, BigDecimal> previous) {
        Map<String, BigDecimal> diff = new LinkedHashMap<>();
        rates.forEach((unit, value) -> {
            if (previous.containsKey(unit)) {
                diff.put(unit, value.subtract(previous.get(unit)));
            }
        });
        return new Snapshot(code(), "ALL", day.atStartOfDay(), CollectorJson.write(json, new ExchangeRateDto.Payload(rates, diff)));
    }

    private Map<String, BigDecimal> fetch(LocalDate day) {
        OpenApiProperties.Source src = props.source(source());
        JsonNode rows = CollectorJson.read(json, client.get(src.url(), Map.of("authkey", src.key(), "data", "AP01",
                "searchdate", day.format(DateTimeFormatter.BASIC_ISO_DATE)), Map.of()));
        Map<String, BigDecimal> rates = new LinkedHashMap<>();
        for (JsonNode row : rows) {
            // result: 1 성공, 2 DATA 코드 오류, 3 인증 오류, 4 일일 한도 초과
            int result = row.path("result").asInt();
            if (result != 1) {
                throw new OpenApiException("수출입은행 result=" + result);
            }
            String unit = row.path("cur_unit").asText();
            if (CURRENCIES.contains(unit)) {
                rates.put(unit, price(row.path("deal_bas_r").asText()));
            }
        }
        return rates;
    }

    private BigDecimal price(String text) {
        try {
            return new BigDecimal(text.replace(",", ""));
        } catch (NumberFormatException e) {
            throw new OpenApiException("환율 값 형식 오류");
        }
    }
}
