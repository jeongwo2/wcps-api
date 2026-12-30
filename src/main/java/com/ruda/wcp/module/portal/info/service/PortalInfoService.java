package com.ruda.wcp.module.portal.info.service;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.openapi.OpenApiProperties;
import com.ruda.wcp.module.portal.info.dto.PortalInfoDtos.Air;
import com.ruda.wcp.integration.publicdata.dto.PublicDataDto.Card;
import com.ruda.wcp.module.portal.info.dto.PortalInfoDtos.Rate;
import com.ruda.wcp.module.portal.info.dto.PortalInfoDtos.Rates;
import com.ruda.wcp.module.portal.info.dto.PortalInfoDtos.Weather;
import com.ruda.wcp.module.portal.info.mapper.InfoMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.info.service.PortalInfoService
 * 프로그램 목적: 배치가 저장해 둔 Open API 값을 카드 상태와 함께 돌려준다. 화면은 외부 API 를 직접 부르지 않는다.
 * -----------------------------------------------------------------------
 * 2026.12.30  WCPS    설계서 v0.4 에 맞춰 날씨·환율 전용 조회를 원천별 카드 조회로 교체
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 조회 전용
public class PortalInfoService {

    /** 대상 통화(확정): 수집기가 저장하는 4종과 같다. */
    private static final List<String> CURRENCIES = List.of("USD", "JPY(100)", "EUR", "CNH");
    private static final List<String> AIR_GRADES = List.of("좋음", "보통", "나쁨", "매우나쁨");

    private final InfoMapper mapper;
    private final ObjectMapper json;
    private final OpenApiProperties props;

    /**
     * 메소드명 : getSummary
     * 하는 일  : 사용 중인 원천마다 최신 값을 상태(OK·DELAYED·EMPTY·ERROR)와 함께 돌려준다.
     * <pre>[사용처] PortalInfoController.summary</pre>
     */
    public List<Card> getSummary() {
        return mapper.selectLatestCards().stream().map(this::toCard).toList();
    }

    /**
     * 메소드명 : getWeather
     * 하는 일  : 기준 사업장의 마지막 날씨·미세먼지를 돌려준다. 수집이 실패하면 직전 값이 DELAYED 로 나간다.
     * <pre>[사용처] PortalInfoController.weather</pre>
     */
    public Weather getWeather() {
        Map<String, Card> cards = cardsByCode();
        Card now = cards.get("WX_NOW");
        Card air = cards.get("AIR");
        JsonNode body = body(now);
        // 보여 줄 마지막 값이 하나도 없을 때만 EMPTY. 있으면 그 값의 상태와 기준 시각을 함께 준다.
        Card last = now != null && now.body() != null ? now : air;
        boolean hasValue = last != null && last.body() != null;
        String status = hasValue ? last.status() : "EMPTY";
        return new Weather(status, props.site().name(), null, decimal(body.path("temp")), null, null, null,
                integer(body.path("humidity")), decimal(body.path("wind")), air(air),
                hasValue ? last.baseAt() : null, "기상청 · 에어코리아");
    }

    /**
     * 메소드명 : getRates
     * 하는 일  : 선택 통화의 마지막 매매기준율·전일 대비·고시일을 돌려준다.
     * @param curUnits 대상 통화 중에서 고른 목록. 비어 있으면 4종 전부
     * @throws BusinessException COM_400 대상이 아닌 통화
     * <pre>[사용처] PortalInfoController.exchangeRates</pre>
     */
    public Rates getRates(List<String> curUnits) {
        List<String> units = curUnits == null || curUnits.isEmpty() ? CURRENCIES : curUnits.stream().distinct().toList();
        if (!CURRENCIES.containsAll(units)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        Card card = cardsByCode().get("FX");
        JsonNode body = body(card);
        List<Rate> items = new ArrayList<>();
        for (String unit : units) {
            BigDecimal price = decimal(body.path("rates").path(unit));
            if (price != null) {
                items.add(new Rate(unit, price, decimal(body.path("diff").path(unit))));
            }
        }
        String status = items.isEmpty() ? "EMPTY" : card.status();
        return new Rates(status, items.isEmpty() ? null : card.baseAt(), items, "한국수출입은행");
    }

    private Map<String, Card> cardsByCode() {
        return getSummary().stream().collect(Collectors.toMap(Card::code, Function.identity()));
    }

    private JsonNode body(Card card) {
        return card == null || card.body() == null ? json.missingNode() : card.body();
    }

    private Air air(Card card) {
        if (card == null || card.body() == null) {
            return null;
        }
        JsonNode body = card.body();
        return new Air(body.path("station").asText(null), grade(body.path("pm10Grade")), grade(body.path("pm25Grade")),
                integer(body.path("pm10")), integer(body.path("pm25")), card.baseAt());
    }

    /** 원천 등급 1~4 를 글자로 바꾼다. 없으면 null. */
    private String grade(JsonNode node) {
        Integer value = integer(node);
        return value == null || value < 1 || value > AIR_GRADES.size() ? null : AIR_GRADES.get(value - 1);
    }

    private Integer integer(JsonNode node) {
        BigDecimal value = decimal(node);
        return value == null ? null : value.intValue();
    }

    // 원천은 값이 없을 때 "-" 나 빈 글자를 주므로 숫자가 아니면 null 로 둔다(0 으로 바꾸지 않는다).
    private BigDecimal decimal(JsonNode node) {
        String text = node.asText("").trim();
        return text.matches("-?\\d+(\\.\\d+)?") ? new BigDecimal(text) : null;
    }

    private Card toCard(CamelHashMap row) {
        String code = row.getString("infoCode");
        String source = row.getString("sourceNm");
        String payload = row.getString("payloadJson");
        if (payload == null) {
            return new Card(code, row.getInteger("failCnt") > 0 ? "ERROR" : "EMPTY", null, source, null);
        }
        // 수집 시각이 원천별 허용 분(stale_min)을 넘으면 지연으로 알린다.
        long minutes = Duration.between(row.getLocalDateTime("collectedAt"), DateTimeUtils.now()).toMinutes();
        // 마지막 수집이 실패했어도(fail_cnt > 0) 저장해 둔 값을 기준 시각과 함께 보여 준다.
        String status = minutes > row.getInteger("staleMin") || row.getInteger("failCnt") > 0 ? "DELAYED" : "OK";
        try {
            return new Card(code, status, row.getLocalDateTime("baseAt"), source, json.readTree(payload));
        } catch (JsonProcessingException e) {
            return new Card(code, "ERROR", null, source, null);
        }
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: 배치 저장 → 최신 행 조회 → 상태 판정 → 응답.
 * [초보자 핵심 개념] 1) 상태값: 빈 값과 실패를 0 이 아닌 글자로 구분한다. 2) JsonNode: 모양이 다른 JSON 을 그대로 전달한다.
 * ============================================================================
 */
