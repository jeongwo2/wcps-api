package com.ruda.wcp.integration.publicdata.service;

import com.ruda.wcp.integration.publicdata.dto.EconomicStatDto;
import com.ruda.wcp.global.openapi.CollectorJson;
import com.ruda.wcp.global.openapi.InfoCollector;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.openapi.OpenApiClient;
import com.ruda.wcp.global.openapi.OpenApiException;
import com.ruda.wcp.global.openapi.OpenApiProperties;

import lombok.RequiredArgsConstructor;

/** 한국은행 ECOS 100대 통계지표. [주의] 인증키가 경로에 들어가므로 URL 을 로그에 남기지 않는다. */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class EconomicStatService implements InfoCollector {

    private final OpenApiClient client;
    private final OpenApiProperties props;
    private final ObjectMapper json;

    @Override
    public String source() {
        return "ecos";
    }

    @Override
    public String code() {
        return "ECOS";
    }

    @Override
    public Snapshot collect() {
        OpenApiProperties.Source src = props.source(source());
        String url = src.url() + "/" + URLEncoder.encode(src.key(), StandardCharsets.UTF_8) + "/json/kr/1/100";
        JsonNode rows = CollectorJson.read(json, client.get(url, Map.of(), Map.of())).at("/KeyStatisticList/row");
        if (!rows.isArray() || rows.isEmpty()) {
            throw new OpenApiException("통계 값 없음");
        }
        List<EconomicStatDto.Item> items = new ArrayList<>();
        rows.forEach(row -> items.add(new EconomicStatDto.Item(row.path("KEYSTAT_NAME").asText(), row.path("DATA_VALUE").asText(),
                row.path("UNIT_NAME").asText(), row.path("CYCLE").asText())));
        return new Snapshot(code(), "ALL", DateTimeUtils.today().atStartOfDay(), CollectorJson.write(json, Map.of("items", items)));
    }
}
