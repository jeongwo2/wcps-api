package com.ruda.wcp.global.util;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import com.ruda.wcp.global.validation.YesNo;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.MapUtils
 * 프로그램 목적: Map 에서 타입별로 값을 안전하게 꺼내고, 키를 camelCase 로 바꾸는 공통 처리를 제공한다.
 *  - 업무 설명: MyBatis resultType=map·외부 API 응답 등 내부 처리용. API 요청·응답에는 Map 대신 DTO 를 쓴다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 타입별 get(String·long·int·BigDecimal·Y/N)  2) 키 camelCase 변환  3) null 값 제거
 * 코딩 순서 : ① null 안전 get → ② StringUtils·NumberUtils 재사용 변환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * Map 유틸 (MyBatis resultType="map"·외부 API 응답 등 내부 처리용).
 * API 요청·응답에는 Map 을 쓰지 않고 Request/Response DTO 를 사용한다 (과다 할당·정보 노출 방지).
 * 비어 있음 확인은 Spring {@code CollectionUtils.isEmpty(map)} 을 사용한다.
 * <pre>
 * getString(row, "USER_NM")           → null 이면 null
 * getString(row, "USER_NM", "-")      → null·공백이면 "-"
 * getLong(row, "CNT", 0L)             → Number·숫자 문자열 모두 변환
 * getYn(row, "USE_YN")                → "Y" 이면 true
 * toCamelCaseKeys(row)                → {USER_ID=..} → {userId=..}
 * removeNullValues(map)               → 값이 null 인 항목 제외 (새 Map)
 * </pre>
 */
public final class MapUtils {

    private static final Set<String> TRUE_VALUES = Set.of(YesNo.Y, "TRUE", "1");

    private MapUtils() {
    }

    public static String getString(Map<String, ?> map, String key) {
        Object value = get(map, key);
        return value == null ? null : value.toString();
    }

    /** null·공백이면 기본값. */
    public static String getString(Map<String, ?> map, String key, String defaultValue) {
        return StringUtils.nvl(get(map, key), defaultValue);
    }

    public static long getLong(Map<String, ?> map, String key, long defaultValue) {
        return NumberUtils.toLong(get(map, key), defaultValue);
    }

    public static int getInt(Map<String, ?> map, String key, int defaultValue) {
        return NumberUtils.toInt(get(map, key), defaultValue);
    }

    /** 변환 불가·없음이면 null. */
    public static BigDecimal getBigDecimal(Map<String, ?> map, String key) {
        return NumberUtils.toBigDecimal(get(map, key));
    }

    /** "Y" / "TRUE" / "1" / Boolean.TRUE 이면 true (대소문자 무시). */
    public static boolean getYn(Map<String, ?> map, String key) {
        Object value = get(map, key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        return value != null && TRUE_VALUES.contains(value.toString().trim().toUpperCase());
    }

    /** 키를 snake_case(대소문자 무관) → camelCase 로 바꾼 새 Map (순서 유지). */
    public static <V> Map<String, V> toCamelCaseKeys(Map<String, V> map) {
        Map<String, V> result = new LinkedHashMap<>();
        if (map != null) {
            map.forEach((key, value) -> result.put(StringUtils.snakeToCamel(key), value));
        }
        return result;
    }

    /** 값이 null 인 항목을 뺀 새 Map (순서 유지). */
    public static <K, V> Map<K, V> removeNullValues(Map<K, V> map) {
        Map<K, V> result = new LinkedHashMap<>();
        if (map != null) {
            map.forEach((key, value) -> {
                if (Objects.nonNull(value)) {
                    result.put(key, value);
                }
            });
        }
        return result;
    }

    /**
     * Map의 모든 값을 문자열로 변환한 새 Map을 반환한다.
     * null 값은 빈 문자열로 변환하며 입력 Map의 순서를 유지한다.
     */
    public static Map<String, String> toStringValues(Map<String, ?> map) {
        Map<String, String> result = new LinkedHashMap<>();
        if (map != null) {
            map.forEach((key, value) -> result.put(key, value == null ? "" : value.toString()));
        }
        return result;
    }

    private static Object get(Map<String, ?> map, String key) {
        return map == null ? null : map.get(key);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 타입별 get(String·long·int·BigDecimal·Y/N)  2) 키 camelCase 변환  3) null 값 제거
 * - 데이터 흐름 : Map → 키 조회 → 타입 변환 → 값(또는 기본값).
 * - 개선 포인트 : 자주 쓰는 동적 결과는 CamelHashMap 을 resultType 으로 쓰면 키 변환이 자동이다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Object 타입 변환 : Map<String, Object> 의 값은 Integer·Long·String 등 무엇이든 될 수 있어 직접 캐스팅하면 ClassCastException 이 난다.
 * 2) 기본값 패턴 : 값이 없을 때 null 대신 기본값을 돌려주면 호출부의 null 체크가 줄어든다.
 * ============================================================================
 */
