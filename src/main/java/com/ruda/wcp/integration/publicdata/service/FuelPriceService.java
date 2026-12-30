package com.ruda.wcp.integration.publicdata.service;

import com.ruda.wcp.integration.publicdata.dto.FuelPriceDto;
import com.ruda.wcp.global.openapi.CollectorJson;
import com.ruda.wcp.global.openapi.InfoCollector;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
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

/** 오피넷 전국 주유소 평균가격(원/L). diff 는 전일 대비. */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class FuelPriceService implements InfoCollector {

    // B027 보통휘발유, D047 자동차경유, B034 고급휘발유, C004 실내등유
    private static final Set<String> PRODUCTS = Set.of("B027", "D047", "B034", "C004");

    private final OpenApiClient client;
    private final OpenApiProperties props;
    private final ObjectMapper json;

    @Override
    public String source() {
        return "opinet";
    }

    @Override
    public String code() {
        return "OIL";
    }

    @Override
    public Snapshot collect() {
        OpenApiProperties.Source src = props.source(source());
        JsonNode rows = CollectorJson.read(json, client.get(src.url(), Map.of("certkey", src.key(), "out", "json"), Map.of()))
                .at("/RESULT/OIL");
        List<FuelPriceDto.Item> items = new ArrayList<>();
        String day = "";
        for (JsonNode row : rows) {
            if (PRODUCTS.contains(row.path("PRODCD").asText())) {
                day = row.path("TRADE_DT").asText();
                items.add(new FuelPriceDto.Item(row.path("PRODCD").asText(), row.path("PRODNM").asText(),
                        number(row.path("PRICE")), number(row.path("DIFF"))));
            }
        }
        // 인증키가 틀리면 오류 대신 빈 목록이 올 수 있어 빈 값은 실패로 본다.
        if (items.isEmpty()) {
            throw new OpenApiException("오피넷 값 없음");
        }
        return new Snapshot(code(), "ALL", baseDay(day).atStartOfDay(), CollectorJson.write(json, Map.of("items", items)));
    }

    private LocalDate baseDay(String day) {
        try {
            return day.isEmpty() ? DateTimeUtils.today() : LocalDate.parse(day, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeParseException e) {
            throw new OpenApiException("유가 기준일 형식 오류");
        }
    }

    private BigDecimal number(JsonNode node) {
        try {
            return new BigDecimal(node.asText().replace("+", "").replace(",", "").trim());
        } catch (NumberFormatException e) {
            throw new OpenApiException("유가 값 형식 오류");
        }
    }
}
