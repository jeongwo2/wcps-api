package com.ruda.wcp.integration.publicdata.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.openapi.OpenApiClient;
import com.ruda.wcp.global.openapi.OpenApiException;
import com.ruda.wcp.global.openapi.CollectorJson;
import com.ruda.wcp.global.openapi.LocationProperties;
import com.ruda.wcp.global.openapi.OpenApiProperties;
import com.ruda.wcp.integration.publicdata.dto.AddressCoordDto.Coordinate;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.Boundary;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.Place;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.Places;
import com.ruda.wcp.integration.publicdata.dto.MapSearchDto.Region;
import com.ruda.wcp.global.openapi.LocationGuard;

import lombok.RequiredArgsConstructor;

/** 지도 검색(국토교통부 브이월드): 좌표→지역 이름, 시·군·구 검색, 경계 조회. 주소→좌표(geocode)는 AddressCoordService 가 쓴다. */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class MapSearchService {

    static final String SOURCE = "vworld";
    /** 선 하나에서 화면에 보낼 최대 점 수. 작은 지도에는 이 정도면 충분하다. */
    private static final int MAX_RING_POINTS = 600;

    private final OpenApiClient client;
    private final OpenApiProperties props;
    private final ObjectMapper json;
    private final LocationProperties settings;
    private final LocationGuard guard;

    /** 내 위치의 시·구 이름. */
    public Region findRegion(BigDecimal lat, BigDecimal lon) {
        // 소수점 3자리(약 100m)면 시·구를 찾기에 충분하다. 필요 이상 정확한 위치는 밖으로 보내지 않는다.
        BigDecimal shortLat = lat.setScale(3, RoundingMode.HALF_UP);
        BigDecimal shortLon = lon.setScale(3, RoundingMode.HALF_UP);
        return guard.run(ready(), Region.class, "region:" + shortLat + "," + shortLon,
                () -> region(shortLat, shortLon, settings.map().timeout()), Region::status, Region::empty);
    }

    /** 기준 위치 후보(시·군·구). */
    public Places findPlaces(String keyword) {
        return guard.run(ready(), Places.class, "places:" + keyword.trim(),
                () -> districts(keyword.trim(), settings.map().timeout()), Places::status, status -> new Places(status, List.of()));
    }

    /** 지도에 그릴 시·군·구 경계. */
    public Boundary findBoundary(String regionCode) {
        return guard.run(ready(), Boundary.class, "boundary:" + regionCode,
                () -> boundary(regionCode, settings.map().timeout()), Boundary::status, status -> new Boundary(status, List.of()));
    }

    private boolean ready() {
        return settings.map().enabled() && SOURCE.equals(LocationGuard.providerName(settings.map().provider()))
                && props.usable(SOURCE);
    }

    private Region region(BigDecimal lat, BigDecimal lon, Duration timeout) {
        String point = lon.toPlainString() + "," + lat.toPlainString();
        return read(call("/req/address", Map.of("service", "address", "request", "getAddress", "version", "2.0",
                "type", "PARCEL", "crs", "EPSG:4326", "point", point), timeout));
    }

    private Places districts(String keyword, Duration timeout) {
        return places(call("/req/search", Map.of("service", "search", "request", "search", "version", "2.0",
                "type", "district", "category", "L2", "query", keyword, "size", "10", "crs", "EPSG:4326"), timeout));
    }

    private Boundary boundary(String regionCode, Duration timeout) {
        Map<String, String> query = new HashMap<>(Map.of("service", "data", "request", "GetFeature",
                "data", "LT_C_ADSIGG_INFO", "attrFilter", "sig_cd:=:" + regionCode, "crs", "EPSG:4326"));
        String domain = props.source(SOURCE).keyId();
        if (domain != null && !domain.isBlank()) {
            query.put("domain", domain);
        }
        return rings(call("/req/data", query, timeout));
    }

    /** 도로명주소의 좌표. 브이월드는 위도·경도만 주므로 UTM-K x, y 는 비운다. */
    /** 도로명주소의 좌표. 브이월드는 위도·경도만 주므로 UTM-K x, y 는 비운다. */
    public Coordinate geocode(String address, Duration timeout) {
        JsonNode response = call("/req/address", Map.of("service", "address", "request", "getCoord", "version", "2.0",
                "type", "road", "crs", "EPSG:4326", "address", address), timeout);
        if ("NOT_FOUND".equals(response.path("status").asText())) {
            return Coordinate.empty("NOT_FOUND");
        }
        JsonNode point = response.path("result").path("point");
        if (!"OK".equals(response.path("status").asText()) || !point.hasNonNull("x") || !point.hasNonNull("y")) {
            throw new OpenApiException("브이월드 오류");
        }
        return new Coordinate("OK", response.path("refined").path("text").asText(address), "", "", null, null,
                new BigDecimal(point.path("y").asText()), new BigDecimal(point.path("x").asText()), 1);
    }

    /** 인증키와 응답 형식을 붙여 호출하고 response 부분을 돌려준다. */
    private JsonNode call(String path, Map<String, String> params, Duration timeout) {
        OpenApiProperties.Source src = props.source(SOURCE);
        Map<String, String> query = new HashMap<>(params);
        query.put("key", src.key());
        query.put("format", "json");
        byte[] body = client.get(src.url().replace("/req/address", path), query, Map.of(), timeout);
        return CollectorJson.read(json, body).path("response");
    }

    private Places places(JsonNode response) {
        String status = response.path("status").asText();
        if (!"OK".equals(status) && !"NOT_FOUND".equals(status)) {
            throw new OpenApiException("브이월드 오류");
        }
        // 명세는 items.item, 실제 응답은 items 목록일 수 있어 둘 다 읽는다.
        JsonNode items = response.path("result").path("items");
        List<Place> found = new ArrayList<>();
        for (JsonNode item : items.isArray() ? items : items.path("item")) {
            String[] names = item.path("title").asText("").split(" ", 2);
            String code = item.path("id").asText("");
            JsonNode point = item.path("point");
            if (!names[0].isBlank() && point.hasNonNull("x") && point.hasNonNull("y")) {
                found.add(new Place(names[0], names.length > 1 ? names[1] : "", new BigDecimal(point.path("y").asText()),
                        new BigDecimal(point.path("x").asText()), code.matches("[1-9][0-9]{4,}") ? code.substring(0, 5) : ""));
            }
        }
        return new Places(found.isEmpty() ? "NOT_FOUND" : "OK", List.copyOf(found));
    }

    private Boundary rings(JsonNode response) {
        String status = response.path("status").asText();
        if (!"OK".equals(status) && !"NOT_FOUND".equals(status)) {
            throw new OpenApiException("브이월드 오류");
        }
        List<List<double[]>> rings = new ArrayList<>();
        for (JsonNode feature : response.path("result").path("featureCollection").path("features")) {
            JsonNode geometry = feature.path("geometry");
            // Polygon 은 선 목록, MultiPolygon 은 그 목록의 목록이다.
            boolean multi = "MultiPolygon".equals(geometry.path("type").asText());
            for (JsonNode polygon : multi ? geometry.path("coordinates") : List.of(geometry.path("coordinates"))) {
                polygon.forEach(ring -> rings.add(thin(ring)));
            }
        }
        return new Boundary(rings.isEmpty() ? "NOT_FOUND" : "OK", rings);
    }

    /** 점이 많으면 일정 간격으로 건너뛰어 응답을 줄인다. */
    private static List<double[]> thin(JsonNode ring) {
        int step = Math.max(1, ring.size() / MAX_RING_POINTS);
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < ring.size(); i += step) {
            points.add(new double[] { ring.path(i).path(0).asDouble(), ring.path(i).path(1).asDouble() });
        }
        return points;
    }

    private Region read(JsonNode response) {
        String status = response.path("status").asText();
        if ("NOT_FOUND".equals(status)) {
            return Region.empty("NOT_FOUND");
        }
        // result 는 목록으로 온다. PARCEL(지번) 결과의 level4LC 가 법정동 코드다.
        JsonNode structure = response.path("result").path(0).path("structure");
        String sido = structure.path("level1").asText("");
        if (!"OK".equals(status) || sido.isBlank()) {
            throw new OpenApiException("브이월드 오류");
        }
        String district = Stream.of("level2", "level3").map(level -> structure.path(level).asText(""))
                .filter(name -> !name.isBlank()).collect(Collectors.joining(" "));
        String code = structure.path("level4LC").asText("");
        return new Region("OK", sido, district, structure.path("level4L").asText(""),
                code.matches("[1-9][0-9]{4,}") ? code.substring(0, 5) : "");
    }
}
