package com.ruda.wcp.integration.publicdata.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.openapi.OpenApiClient;
import com.ruda.wcp.global.openapi.OpenApiException;
import com.ruda.wcp.global.openapi.CollectorJson;
import com.ruda.wcp.global.openapi.LocationProperties;
import com.ruda.wcp.global.openapi.OpenApiProperties;
import com.ruda.wcp.integration.publicdata.dto.AddressCoordDto.AddressRegion;
import com.ruda.wcp.integration.publicdata.dto.AddressCoordDto.AddressRegions;
import com.ruda.wcp.integration.publicdata.dto.AddressCoordDto.Coordinate;
import com.ruda.wcp.global.openapi.LocationGuard;
import com.ruda.wcp.global.util.UtmkConverter;

import lombok.RequiredArgsConstructor;

/**
 * 주소·좌표(행정안전부 도로명주소): 주소 검색과 건물 좌표. 검색 API 와 좌표 API 의 승인키는 서로 다르다.
 * 좌표 제공처 설정이 vworld_geocoder 면 좌표만 브이월드(MapSearchService)에서 받는다.
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class AddressCoordService {

    private static final String SEARCH = "juso-search";
    private static final String COORD = "juso-coord";
    private static final String VWORLD_GEOCODER = "vworld_geocoder";
    private static final String JUSO_COORD = "juso_coord";
    /** 좌표제공 API 에 그대로 넘기는 검색 결과 항목 */
    private static final List<String> BUILDING_KEYS = List.of("admCd", "rnMgtSn", "udrtYn", "buldMnnm", "buldSlno");

    private final OpenApiClient client;
    private final OpenApiProperties props;
    private final ObjectMapper json;
    private final LocationProperties settings;
    private final LocationGuard guard;
    private final MapSearchService mapSearch;

    /** 거주지 주소 후보와 실거래가 지역 코드. */
    public AddressRegions findAddressRegions(String keyword) {
        return guard.run(settings.map().enabled() && props.usable(SEARCH), AddressRegions.class, "address:" + keyword.trim(),
                () -> regions(keyword.trim(), settings.map().timeout()),
                AddressRegions::status, status -> new AddressRegions(status, List.of()));
    }

    /** 도로명주소의 건물 좌표. 제공처는 설정(juso_coord, vworld_geocoder)을 따른다. */
    public Coordinate findCoordinate(String keyword) {
        String provider = LocationGuard.providerName(settings.coord().provider());
        boolean geocoder = VWORLD_GEOCODER.equals(provider);
        boolean ready = settings.coord().enabled() && (geocoder ? props.usable(MapSearchService.SOURCE)
                : JUSO_COORD.equals(provider) && props.usable(SEARCH) && props.usable(COORD));
        return guard.run(ready, Coordinate.class, "coord:" + keyword.trim(), () -> geocoder
                ? mapSearch.geocode(keyword.trim(), settings.coord().timeout())
                : jusoCoordinate(keyword.trim(), settings.coord().timeout()), Coordinate::status, Coordinate::empty);
    }

    /** 주소 후보와 법정동 코드 앞 5자리(실거래가 조회 지역). */
    private AddressRegions regions(String keyword, Duration timeout) {
        JsonNode found = call(SEARCH, Map.of("keyword", keyword, "currentPage", "1", "countPerPage", "10"), timeout);
        List<AddressRegion> items = new ArrayList<>();
        for (JsonNode address : found.path("juso")) {
            String code = address.path("admCd").asText();
            String label = address.path("roadAddr").asText();
            if (code.matches("[1-9][0-9]{9}") && !label.isBlank()) {
                items.add(new AddressRegion(label, code.substring(0, 5), address.path("siNm").asText(), address.path("sggNm").asText()));
            }
        }
        return new AddressRegions(items.isEmpty() ? "NOT_FOUND" : "OK", List.copyOf(items));
    }

    private Coordinate jusoCoordinate(String keyword, Duration timeout) {
        // [1 단계] 주소 검색: 가장 잘 맞는 첫 번째 건물을 고른다.
        JsonNode found = call(SEARCH, Map.of("keyword", keyword, "currentPage", "1", "countPerPage", "1"), timeout);
        JsonNode building = found.path("juso").path(0);
        if (building.isMissingNode()) {
            return Coordinate.empty("NOT_FOUND");
        }
        // [2 단계] 건물 식별값으로 출입구 좌표를 조회한다.
        Map<String, String> query = new HashMap<>();
        BUILDING_KEYS.forEach(name -> query.put(name, building.path(name).asText()));
        JsonNode point = call(COORD, query, timeout).path("juso").path(0);
        if (point.path("entX").asText("").isBlank()) {
            return Coordinate.empty("NOT_FOUND");
        }
        BigDecimal x = new BigDecimal(point.path("entX").asText());
        BigDecimal y = new BigDecimal(point.path("entY").asText());
        BigDecimal[] latLon = UtmkConverter.toWgs84(x, y);
        return new Coordinate("OK", building.path("roadAddr").asText(), building.path("zipNo").asText(),
                building.path("bdNm").asText(), x, y, latLon[0], latLon[1], found.path("common").path("totalCount").asInt());
    }

    /** 승인키를 붙여 호출하고 results 를 돌려준다. errorCode 가 0 이 아니면 실패다. */
    private JsonNode call(String source, Map<String, String> params, Duration timeout) {
        OpenApiProperties.Source src = props.source(source);
        Map<String, String> query = new HashMap<>(params);
        query.put("confmKey", src.key());
        query.put("resultType", "json");
        JsonNode results = CollectorJson.read(json, client.get(src.url(), query, Map.of(), timeout)).path("results");
        if (!"0".equals(results.path("common").path("errorCode").asText())) {
            throw new OpenApiException("도로명주소 오류");
        }
        return results;
    }
}
