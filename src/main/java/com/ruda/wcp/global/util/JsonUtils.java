package com.ruda.wcp.global.util;

import java.util.List;
import java.util.Map;

import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.JsonUtils
 * 프로그램 목적: 이력 저장·외부 연계 등 내부 처리용 JSON 변환을 안전한 설정으로 공통 제공한다.
 *  - 업무 설명: Controller 입출력은 Spring MVC 가 변환한다. 이 유틸은 서비스 내부에서 객체 ↔ JSON 문자열이 필요할 때만 쓴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 객체 → JSON  2) JSON → 객체·Map·List  3) 객체 간 변환·형식 검사
 * 코딩 순서 : ① ObjectMapper 설정(Spring 기본과 동일) → ② 변환 메서드 → ③ 예외를 원문 없는 메시지로 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * JSON 변환 유틸 (이력 저장, 외부 연계 본문, Map ↔ DTO 변환 등 내부 처리용).
 * Controller 요청·응답 변환은 Spring MVC 가 하므로 이 유틸을 쓰지 않는다.
 * <ul>
 *   <li>Spring 기본 설정과 같은 빌더 사용: Java Time(jsr310), 알 수 없는 속성 무시, 날짜는 ISO 문자열</li>
 *   <li>다형성 역직렬화(Default Typing)는 켜지 않는다 (역직렬화 취약점 방지)</li>
 *   <li>실패 시 예외 메시지에 원문 JSON 을 넣지 않는다 (개인정보·비밀정보 노출 방지)</li>
 * </ul>
 * <pre>
 * toJson(dto)                                   → "{\"codeGrpCode\":\"USE_YN\"}"
 * fromJson(json, CodeGroup.class)
 * fromJson(json, new TypeReference&lt;List&lt;Code&gt;&gt;() { })
 * toMap(json)  /  toList(json, Code.class)
 * convert(map, CodeGroup.class)                 → Map ↔ DTO
 * isValidJson("{")                              → false
 * </pre>
 */
public final class JsonUtils {

    private static final ObjectMapper MAPPER = Jackson2ObjectMapperBuilder.json()
            .featuresToDisable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .build();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private JsonUtils() {
    }

    /** 객체 → JSON. null 이면 null. */
    public static String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return MAPPER.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON 변환에 실패했습니다.", e.getCause());
        }
    }

    /** 객체 → 들여쓰기 JSON (디버깅·문서용). */
    public static String toPrettyJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON 변환에 실패했습니다.", e.getCause());
        }
    }

    /** JSON → 객체. null·빈 문자열이면 null, 형식 오류는 IllegalArgumentException. */
    public static <T> T fromJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw parseError();
        }
    }

    /** JSON → 제네릭 타입 (List&lt;Dto&gt;, Map&lt;String, Dto&gt; 등). */
    public static <T> T fromJson(String json, TypeReference<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return MAPPER.readValue(json, type);
        } catch (JsonProcessingException e) {
            throw parseError();
        }
    }

    /** JSON 객체 → Map. null·빈 문자열이면 빈 Map. */
    public static Map<String, Object> toMap(String json) {
        Map<String, Object> result = fromJson(json, MAP_TYPE);
        return result == null ? Map.of() : result;
    }

    /** JSON 배열 → List. null·빈 문자열이면 빈 목록. */
    public static <T> List<T> toList(String json, Class<T> elementType) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return MAPPER.readValue(json, MAPPER.getTypeFactory().constructCollectionType(List.class, elementType));
        } catch (JsonProcessingException e) {
            throw parseError();
        }
    }

    /** 객체 간 변환 (Map → DTO, DTO → Map 등). null 이면 null. */
    public static <T> T convert(Object value, Class<T> type) {
        if (value == null) {
            return null;
        }
        try {
            return MAPPER.convertValue(value, type);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("객체 변환에 실패했습니다.");
        }
    }

    /** 올바른 JSON 인지. */
    public static boolean isValidJson(String json) {
        if (json == null || json.isBlank()) {
            return false;
        }
        try {
            MAPPER.readTree(json);
            return true;
        } catch (JsonProcessingException e) {
            // 형식 오류 → false (원문은 로그에 남기지 않음)
            return false;
        }
    }

    private static IllegalArgumentException parseError() {
        // 원인 예외 메시지에 JSON 원문 일부가 포함될 수 있어 cause 를 연결하지 않는다
        return new IllegalArgumentException("JSON 형식이 올바르지 않습니다.");
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 객체 → JSON  2) JSON → 객체·Map·List  3) 객체 간 변환·형식 검사
 * - 데이터 흐름 : 객체 ↔ (Jackson ObjectMapper) ↔ JSON 문자열.
 * - 개선 포인트 : Spring 의 ObjectMapper Bean 설정(yml spring.jackson.*)을 바꾸면 이 유틸 설정도 맞춰야 한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) TypeReference : List<Code> 같은 제네릭 타입은 실행 중 타입 정보가 지워진다. TypeReference 로 실제 타입을 Jackson 에 알려 준다.
 * 2) 역직렬화 보안 : JSON 안의 클래스 이름으로 객체를 만드는 기능(Default Typing)은 원격 코드 실행 취약점의 원인이라 켜지 않는다.
 * ============================================================================
 */
