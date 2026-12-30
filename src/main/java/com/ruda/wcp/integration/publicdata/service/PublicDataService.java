package com.ruda.wcp.integration.publicdata.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.StreamSupport;

import org.springframework.stereotype.Service;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.openapi.CollectorJson;
import com.ruda.wcp.global.openapi.ExtText;
import com.ruda.wcp.global.openapi.InfoCollector;
import com.ruda.wcp.global.openapi.InfoCollector.Snapshot;
import com.ruda.wcp.global.openapi.InfoErrorCode;
import com.ruda.wcp.global.openapi.OpenApiClient;
import com.ruda.wcp.global.openapi.OpenApiException;
import com.ruda.wcp.global.openapi.OpenApiProperties;
import com.ruda.wcp.global.openapi.XmlSupport;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.KoreanValidationUtils;
import com.ruda.wcp.integration.publicdata.dto.PublicDataDto.BizResult;
import com.ruda.wcp.integration.publicdata.dto.PublicDataDto.Card;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 공공데이터포털(data.go.kr) 연계를 한곳에 모은 서비스.
 *
 * <pre>
 * 1) 화면이 바로 조회  : getLocalConditions(날씨·대기), getApartmentTrades(실거래가), verify·status(사업자 확인)
 * 2) 정시 수집(저장용) : collectWeather, collectAir, collectStock, collectApartmentTrades, collectNews
 *                        → collectors() 로 InfoCollectJob 에 넘긴다.
 * </pre>
 * [주의] 사업자 확인 입력값(번호·개업일·대표자명)은 저장하지도 로그에 남기지도 않는다. DB 트랜잭션 없음.
 */
@Slf4j
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class PublicDataService {

    // 설정(wcps.openapi.sources)의 원천 이름
    private static final String KMA = "kma-now";
    private static final String AIR = "air";
    private static final String STOCK = "stock";
    private static final String APT = "apt-trade";
    private static final String POLICY = "policy";
    private static final String NTS = "nts";

    private static final List<String> STOCK_INDEXES = List.of("코스피", "코스닥");
    private static final int STOCK_LOOKBACK_DAYS = 14;
    private static final int MAX_TRADES = 20;
    private static final int MAX_NEWS = 10;
    private static final DateTimeFormatter NEWS_APPROVED = DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss");

    private final OpenApiClient client;
    private final OpenApiProperties props;
    private final ObjectMapper json;

    /** 정시 수집할 원천 목록. 코드는 tb_info_source.info_code 와 같다. */
    public List<InfoCollector> collectors() {
        return List.of(InfoCollector.of(KMA, "WX_NOW", this::collectWeather), InfoCollector.of(AIR, "AIR", this::collectAir),
                InfoCollector.of(STOCK, "STOCK", this::collectStock),
                InfoCollector.of(APT, "APT_TRADE", this::collectApartmentTrades),
                InfoCollector.of(POLICY, "NEWS", this::collectNews));
    }

    /* ===== 화면이 바로 조회 ===== */

    /**
     * 메소드명 : getLocalConditions
     * 하는 일  : 현재 위치 격자의 날씨와 선택한 측정소(또는 시·군·구)의 대기질 카드를 돌려준다.
     * <pre>[사용처] PublicDataController.localConditions</pre>
     */
    public List<Card> getLocalConditions(int nx, int ny, String station, String sido, String district) {
        List<Card> cards = new ArrayList<>();
        cards.add(localCard("WX_NOW", "기상청", "kma-now", () -> collectWeatherAt(nx, ny)));
        String selected = station != null ? station
                : nx == props.site().nx() && ny == props.site().ny() ? props.site().station() : null;
        if (station == null && sido != null) {
            cards.add(localCard("AIR", "에어코리아", "air", () -> collectAirNear(sido, district == null ? "" : district)));
        } else if (selected != null) {
            cards.add(localCard("AIR", "에어코리아", "air", () -> collectAirAt(selected)));
        }
        return cards;
    }

    private Card localCard(String code, String source, String key, Supplier<Snapshot> collect) {
        if (!props.usable(key)) return new Card(code, "EMPTY", null, source, null);
        try {
            Snapshot data = collect.get();
            return new Card(code, "OK", data.baseAt(), source, json.readTree(data.payloadJson()));
        } catch (OpenApiException | JsonProcessingException e) {
            return new Card(code, "ERROR", null, source, null);
        }
    }

    /**
     * 메소드명 : getApartmentTrades
     * 하는 일  : 이번 달 거래를 조회하고, 아직 없으면 지난달 거래를 돌려준다.
     * <pre>[사용처] PublicDataController.apartmentTrades</pre>
     */
    public Map<String, Object> getApartmentTrades(String region) {
        LocalDate month = DateTimeUtils.today().withDayOfMonth(1);
        if (!props.usable("apt-trade")) {
            return Map.of("status", "UNAVAILABLE", "month", month.toString().substring(0, 7));
        }
        var items = findTrades(region, month);
        if (items.isEmpty()) {
            month = month.minusMonths(1);
            items = findTrades(region, month);
        }
        return Map.of("status", items.isEmpty() ? "EMPTY" : "OK",
                "region", region, "month", month.toString().substring(0, 7), "items", items);
    }

    /* ===== 날씨(기상청) ===== */

    /** 기상청 초단기실황: 기준 사업장. 응답 항목 이름은 키 발급 뒤 실제 응답으로 확인 필요. */
    public Snapshot collectWeather() {
        return collectWeatherAt(props.site().nx(), props.site().ny());
    }

    public Snapshot collectWeatherAt(int nx, int ny) {
        OpenApiProperties.Source src = props.source(KMA);
        // 매시 자료는 정시 뒤에 올라오므로 40분을 빼고 시각을 정한다.
        LocalDateTime base = DateTimeUtils.now().minusMinutes(40).truncatedTo(ChronoUnit.HOURS);
        JsonNode root = CollectorJson.read(json, client.get(src.url(), Map.of(
                "serviceKey", src.key(), "pageNo", "1", "numOfRows", "100", "dataType", "JSON",
                "base_date", base.format(DateTimeFormatter.BASIC_ISO_DATE),
                "base_time", base.format(DateTimeFormatter.ofPattern("HHmm")),
                "nx", String.valueOf(nx), "ny", String.valueOf(ny)), Map.of()));
        if (!"00".equals(root.at("/response/header/resultCode").asText())) {
            throw new OpenApiException("기상청 오류");
        }
        Map<String, String> values = new LinkedHashMap<>();
        root.at("/response/body/items/item").forEach(item -> values.put(item.path("category").asText(), item.path("obsrValue").asText()));
        if (!values.containsKey("T1H")) {
            throw new OpenApiException("기온 없음");
        }
        String payload = CollectorJson.write(json, Map.of("temp", values.get("T1H"), "humidity", values.getOrDefault("REH", ""),
                "wind", values.getOrDefault("WSD", ""), "rainType", values.getOrDefault("PTY", "0")));
        return new Snapshot("WX_NOW", nx + "-" + ny, base, payload);
    }

    /* ===== 대기질(에어코리아) ===== */

    /** 에어코리아: 기준 사업장 측정소. 원천 값은 고치지 않고 저장한다(변경금지). */
    public Snapshot collectAir() {
        return collectAirAt(props.site().station());
    }

    public Snapshot collectAirAt(String station) {
        OpenApiProperties.Source src = props.source(AIR);
        JsonNode root = CollectorJson.read(json, client.get(src.url(), Map.of(
                "serviceKey", src.key(), "returnType", "json", "numOfRows", "1", "pageNo", "1",
                "stationName", station, "dataTerm", "DAILY", "ver", "1.3"), Map.of()));
        JsonNode item = root.at("/response/body/items/0");
        if (!"00".equals(root.at("/response/header/resultCode").asText()) || item.isMissingNode()) {
            throw new OpenApiException("대기 측정값 없음");
        }
        return airSnapshot(station, item);
    }

    /**
     * 내 위치의 대기질: 시·도 전체 측정소 중 이름이 시·군·구와 같은 곳을 쓰고, 없으면 시·도 평균을 보여 준다.
     * [주의] 읍·면·동 이름은 다른 시에도 같은 이름이 있어 측정소를 찾는 데 쓰지 않는다.
     *
     * @param sido     "서울특별시" 같은 시·도 이름
     * @param district "강남구", "성남시 분당구" 같은 시·군·구 이름
     */
    public Snapshot collectAirNear(String sido, String district) {
        OpenApiProperties.Source src = props.source(AIR);
        String shortSido = shortSido(sido);
        JsonNode root = CollectorJson.read(json, client.get(src.url().replace("getMsrstnAcctoRltmMesureDnsty", "getCtprvnRltmMesureDnsty"),
                Map.of("serviceKey", src.key(), "returnType", "json", "numOfRows", "700", "pageNo", "1",
                        "sidoName", shortSido, "ver", "1.3"), Map.of()));
        JsonNode items = root.at("/response/body/items");
        if (!"00".equals(root.at("/response/header/resultCode").asText()) || items.isEmpty()) {
            throw new OpenApiException("대기 측정값 없음");
        }
        List<String> names = List.of(district.split(" "));
        for (JsonNode item : items) {
            if (names.contains(item.path("stationName").asText())) {
                return airSnapshot(item.path("stationName").asText(), item);
            }
        }
        return airAverage(shortSido + " 평균", items);
    }

    /** 에어코리아 시·도 이름은 두 글자다(충청북도 → 충북, 경상남도 → 경남, 서울특별시 → 서울). */
    private static String shortSido(String sido) {
        if (sido.length() < 3) {
            return sido;
        }
        boolean northSouth = sido.startsWith("충청") || sido.startsWith("경상") || sido.startsWith("전라");
        return northSouth ? "" + sido.charAt(0) + sido.charAt(2) : sido.substring(0, 2);
    }

    private Snapshot airSnapshot(String station, JsonNode item) {
        String payload = CollectorJson.write(json, Map.of("station", station,
                "pm10", item.path("pm10Value").asText("-"), "pm25", item.path("pm25Value").asText("-"),
                "o3", item.path("o3Value").asText("-"), "pm10Grade", item.path("pm10Grade1h").asText(""),
                "pm25Grade", item.path("pm25Grade1h").asText("")));
        return new Snapshot("AIR", station, parseTime(item.path("dataTime").asText()), payload);
    }

    /** 시·도 평균. 측정 중지("-")인 값은 빼고 계산한다. 등급은 원천에 없으므로 비운다. */
    private Snapshot airAverage(String label, JsonNode items) {
        String payload = CollectorJson.write(json, Map.of("station", label,
                "pm10", mean(items, "pm10Value", 0), "pm25", mean(items, "pm25Value", 0), "o3", mean(items, "o3Value", 3),
                "pm10Grade", "", "pm25Grade", ""));
        return new Snapshot("AIR", label, parseTime(items.path(0).path("dataTime").asText()), payload);
    }

    private static String mean(JsonNode items, String field, int scale) {
        List<BigDecimal> values = StreamSupport.stream(items.spliterator(), false)
                .map(item -> item.path(field).asText(""))
                .map(value -> value.matches("[0-9]+([.][0-9]+)?") ? new BigDecimal(value) : null)
                .filter(Objects::nonNull).toList();
        if (values.isEmpty()) {
            return "-";
        }
        return values.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(values.size()), scale, RoundingMode.HALF_UP).toPlainString();
    }

    /** "2026-12-29 24:00" 처럼 24시로 오는 값은 다음 날 0시로 바꾼다. */
    private static LocalDateTime parseTime(String value) {
        if (value.length() != 16) {
            throw new OpenApiException("측정 시각 형식 오류");
        }
        try {
            return LocalDate.parse(value.substring(0, 10)).atStartOfDay()
                    .plusHours(Integer.parseInt(value.substring(11, 13))).plusMinutes(Integer.parseInt(value.substring(14)));
        } catch (DateTimeParseException | NumberFormatException e) {
            throw new OpenApiException("측정 시각 형식 오류");
        }
    }

    /* ===== 증시(금융위원회) ===== */

    /** 금융위원회 지수시세(KOSPI·KOSDAQ). 실시간이 아니라 전 영업일 종가다. 이용 조건은 확인 필요. */
    public Snapshot collectStock() {
        List<Map<String, Object>> items = new ArrayList<>();
        String latest = "";
        for (String name : STOCK_INDEXES) {
            JsonNode row = latestStockRow(name);
            String baseDate = row.path("basDt").asText();
            latest = baseDate.compareTo(latest) > 0 ? baseDate : latest;
            items.add(stockItem(row));
        }
        try {
            return new Snapshot("STOCK", "ALL", LocalDate.parse(latest, DateTimeFormatter.BASIC_ISO_DATE).atStartOfDay(),
                    CollectorJson.write(json, Map.of("items", items)));
        } catch (DateTimeParseException e) {
            throw new OpenApiException("지수 기준일 형식 오류");
        }
    }

    // 연휴를 건너뛰도록 14일 전부터 받고 가장 최근 기준일 행을 고른다.
    private JsonNode latestStockRow(String name) {
        OpenApiProperties.Source src = props.source(STOCK);
        String begin = DateTimeUtils.today().minusDays(STOCK_LOOKBACK_DAYS).format(DateTimeFormatter.BASIC_ISO_DATE);
        JsonNode response = CollectorJson.read(json, client.get(src.url(), Map.of("serviceKey", src.key(),
                "resultType", "json", "idxNm", name, "beginBasDt", begin, "numOfRows", "30", "pageNo", "1"), Map.of()))
                .path("response");
        if (!"00".equals(response.at("/header/resultCode").asText())) {
            throw new OpenApiException("지수시세 오류");
        }
        JsonNode pick = null;
        for (JsonNode row : response.at("/body/items/item")) {
            if (pick == null || row.path("basDt").asText().compareTo(pick.path("basDt").asText()) > 0) {
                pick = row;
            }
        }
        if (pick == null) {
            throw new OpenApiException("지수 값 없음");
        }
        return pick;
    }

    private Map<String, Object> stockItem(JsonNode row) {
        try {
            return Map.of("name", row.path("idxNm").asText(), "close", new BigDecimal(row.path("clpr").asText()),
                    "diff", new BigDecimal(row.path("vs").asText()), "rate", new BigDecimal(row.path("fltRt").asText()));
        } catch (NumberFormatException e) {
            throw new OpenApiException("지수 값 형식 오류");
        }
    }

    /* ===== 아파트 실거래가(국토교통부) ===== */

    /** 국토교통부 아파트 매매 실거래가(XML): 기준 사업장 지역의 이번 달. */
    public Snapshot collectApartmentTrades() {
        LocalDate today = DateTimeUtils.today();
        String region = props.site().lawdCd();
        return new Snapshot("APT_TRADE", region, today.atStartOfDay(),
                CollectorJson.write(json, Map.of("items", findTrades(region, today))));
    }

    /** 지역의 해당 월 아파트 매매 거래를 조회한다. */
    public List<Map<String, String>> findTrades(String region, LocalDate month) {
        OpenApiProperties.Source src = props.source(APT);
        Element root = XmlSupport.parse(client.get(src.url(), Map.of("serviceKey", src.key(), "LAWD_CD", region,
                "DEAL_YMD", month.format(DateTimeFormatter.ofPattern("yyyyMM")), "pageNo", "1", "numOfRows", "1000"), Map.of()));
        if (!XmlSupport.text(root, "resultCode").matches("0+")) {
            throw new OpenApiException("국토부 오류");
        }
        NodeList nodes = root.getElementsByTagName("item");
        List<Map<String, String>> items = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            items.add(trade((Element) nodes.item(i)));
        }
        items.sort(Comparator.comparing((Map<String, String> item) -> item.get("date")).reversed());
        return items.stream().filter(item -> item.get("canceled").isBlank()).limit(MAX_TRADES).toList();
    }

    private Map<String, String> trade(Element item) {
        try {
            String date = "%s-%02d-%02d".formatted(XmlSupport.text(item, "dealYear"),
                    Integer.parseInt(XmlSupport.text(item, "dealMonth")), Integer.parseInt(XmlSupport.text(item, "dealDay")));
            return Map.of("apt", XmlSupport.text(item, "aptNm"), "area", XmlSupport.text(item, "excluUseAr"), "floor", XmlSupport.text(item, "floor"),
                    "amount", XmlSupport.text(item, "dealAmount"), "date", date, "canceled", XmlSupport.text(item, "cdealType"));
        } catch (NumberFormatException e) {
            throw new OpenApiException("거래일 형식 오류");
        }
    }

    /* ===== 정책뉴스(정책브리핑) ===== */

    /** 정책브리핑 정책뉴스(XML). 최근 3일만 받고 본문은 저장하지 않는다. */
    public Snapshot collectNews() {
        OpenApiProperties.Source src = props.source(POLICY);
        LocalDate today = DateTimeUtils.today();
        Element root = XmlSupport.parse(client.get(src.url(), Map.of("serviceKey", src.key(),
                "startDate", today.minusDays(2).format(DateTimeFormatter.BASIC_ISO_DATE),
                "endDate", today.format(DateTimeFormatter.BASIC_ISO_DATE)), Map.of()));
        if (!XmlSupport.text(root, "resultCode").matches("0+")) {
            throw new OpenApiException("정책뉴스 오류");
        }
        NodeList nodes = root.getElementsByTagName("NewsItem");
        List<Map<String, String>> items = new ArrayList<>();
        for (int i = 0; i < nodes.getLength(); i++) {
            Element item = (Element) nodes.item(i);
            String title = ExtText.plain(XmlSupport.text(item, "Title"));
            String link = XmlSupport.text(item, "OriginalUrl");
            if (!title.isEmpty() && ExtText.isWebLink(link)) {
                items.add(Map.of("title", title, "link", link, "ministry", XmlSupport.text(item, "MinisterCode"),
                        "date", isoTime(XmlSupport.text(item, "ApproveDate"))));
            }
        }
        items.sort(Comparator.comparing((Map<String, String> item) -> item.get("date")).reversed());
        return new Snapshot("NEWS", "ALL", DateTimeUtils.now().truncatedTo(ChronoUnit.HOURS),
                CollectorJson.write(json, Map.of("items", items.stream().limit(MAX_NEWS).toList())));
    }

    // 'MM/dd/yyyy HH:mm:ss' 를 'yyyy-MM-ddTHH:mm' 으로 바꾼다. 형식이 다르면 비운다.
    private String isoTime(String value) {
        try {
            return LocalDateTime.parse(value, NEWS_APPROVED).format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm"));
        } catch (DateTimeParseException e) {
            return "";
        }
    }

    /* ===== 사업자 확인(국세청) ===== */

    /**
     * 메소드명 : verify
     * 하는 일  : 사업자번호·개업일·대표자명이 국세청 등록 정보와 맞는지 확인하고 현재 상태도 돌려준다.
     * @throws BusinessException COM_400 검증번호 오류, INFO_503 원천 미설정·호출 실패
     * <pre>[사용처] PartnerBizCheckController.verify</pre>
     */
    public BizResult verify(String bizRegNo, String openDt, String ceoName) {
        requireNumber(bizRegNo);
        JsonNode data = callNts("/validate", Map.of("businesses",
                List.of(Map.of("b_no", bizRegNo, "start_dt", openDt, "p_nm", ceoName))));
        return bizResult("01".equals(data.path("valid").asText()), data.path("status"));
    }

    /**
     * 메소드명 : status
     * 하는 일  : 사업자번호의 계속·휴업·폐업 상태를 조회한다.
     * @throws BusinessException COM_400 검증번호 오류, INFO_503 원천 미설정·호출 실패
     * <pre>[사용처] PartnerBizCheckController.status</pre>
     */
    public BizResult status(String bizRegNo) {
        requireNumber(bizRegNo);
        return bizResult(null, callNts("/status", Map.of("b_no", List.of(bizRegNo))));
    }

    // 검증번호가 틀린 번호는 국세청에 보내지 않는다.
    private void requireNumber(String number) {
        if (!KoreanValidationUtils.isValidBizNo(number)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    private BizResult bizResult(Boolean matched, JsonNode status) {
        return new BizResult(matched, status.path("b_stt_cd").asText(""), status.path("b_stt").asText(""),
                status.path("tax_type").asText(""));
    }

    private JsonNode callNts(String path, Object request) {
        if (!props.usable(NTS)) {
            throw new BusinessException(InfoErrorCode.SOURCE_UNAVAILABLE);
        }
        OpenApiProperties.Source src = props.source(NTS);
        try {
            JsonNode root = json.readTree(
                    client.postJson(src.url() + path, Map.of("serviceKey", src.key()), json.writeValueAsString(request)));
            JsonNode data = root.at("/data/0");
            if (!"OK".equals(root.path("status_code").asText()) || data.isMissingNode()) {
                throw new OpenApiException("국세청 오류");
            }
            return data;
        } catch (IOException | OpenApiException e) {
            log.warn("[BizVerify] 호출 실패: {}", e.getClass().getSimpleName());
            throw new BusinessException(InfoErrorCode.SOURCE_UNAVAILABLE);
        }
    }
}
