package com.ruda.wcp.global.util;

import java.io.Serial;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.CamelHashMap
 * 프로그램 목적: MyBatis 결과의 snake_case 컬럼명(USER_ID)을 camelCase 키(userId)로 자동 저장하고, 타입별로 안전하게 꺼내게 한다.
 *  - 업무 설명: 조인·집계·동적 컬럼 조회 결과(SELECT resultType), 동적 SQL 파라미터에 사용한다.
 *               단일 테이블 CRUD 는 모델(BaseAuditModel 상속)을 쓴다. 선택 기준은 CLAUDE.md 참고.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 저장 시 키 camelCase 변환  2) 조회 시 snake_case·camelCase 모두 허용  3) 타입별 null 안전 조회(getString, getLong, getLocalDateTime ...)
 * 코딩 순서 : ① HashMap 상속 → ② 키를 넣고 꺼내는 메서드(put·get 계열) 재정의 → ③ 타입 변환 getter → ④ 체이닝 set
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성 (ACRS CamelHashMap 이관, 변환·숫자 처리는 StringUtils·NumberUtils·MapUtils 재사용)
 * 2026.11.11  WCPS    getLocalDateTime·getLocalDate 추가 (드라이버별 일시 타입 차이 흡수)
 * ============================================================================
 * 사용 예)
 *   <select id="selectStats" resultType="com.ruda.wcp.global.util.CamelHashMap"> ... </select>
 *   CamelHashMap row = mapper.selectStats();
 *   row.getString("userNm");  row.getString("USER_NM");  row.getLong("loginCnt", 0L);
 *   mapper.selectByParams(new CamelHashMap().set("dept_id", 100L).set("useYn", "Y"));
 *
 * [사용 제한] API 요청·응답(@RequestBody, 반환 타입)에는 쓰지 않는다 → 전용 Request/Response DTO 사용 (과다 할당·정보 노출 방지)
 */
public class CamelHashMap extends HashMap<String, Object> {

    // HashMap 은 직렬화(Serializable) 가능 클래스 → 버전 식별자 명시 (Sparrow·컴파일 경고 방지)
    @Serial // 직렬화 버전 필드임을 컴파일러에 알림
    private static final long serialVersionUID = 1L;

    public CamelHashMap() {
        super();
    }

    /**
     * 메소드명 : from
     * 하는 일  : 일반 Map 을 키가 camelCase 인 CamelHashMap 으로 복사한다
     * @param source 원본 Map (null 이면 빈 Map)
     * @return 새 CamelHashMap
     */
    public static CamelHashMap from(Map<String, ?> source) {
        CamelHashMap result = new CamelHashMap();
        if (source != null) {
            result.putAll(source);
        }
        return result;
    }

    /**
     * 메소드명 : put
     * 하는 일  : 키를 camelCase 로 바꿔 저장한다. MyBatis 가 컬럼명으로 put() 할 때 자동 적용된다.
     * @param key   키 (USER_ID, user_id, userId 모두 → userId)
     * @param value 값
     * @return 이전 값 (없으면 null)
     */
    @Override // HashMap.put 재정의
    public Object put(String key, Object value) {
        return super.put(normalize(key), value);
    }

    // [주의] HashMap.putAll·putIfAbsent·getOrDefault·containsKey·remove 는 내부에서 put()/get() 을 거치지 않는다
    //        → 재정의하지 않으면 키 변환이 빠져 snake_case 키로 저장·조회 실패가 생긴다
    @Override // 여러 건 저장도 키 변환
    public void putAll(Map<? extends String, ?> map) {
        map.forEach(this::put);
    }

    @Override // 없을 때만 저장도 키 변환
    public Object putIfAbsent(String key, Object value) {
        return super.putIfAbsent(normalize(key), value);
    }

    /**
     * 메소드명 : get
     * 하는 일  : camelCase·snake_case 어느 쪽 키로도 조회한다
     * @param key 키
     * @return 값 (없으면 null)
     */
    @Override // HashMap.get 재정의
    public Object get(Object key) {
        return super.get(normalizeKey(key));
    }

    @Override // 기본값 조회도 키 변환
    public Object getOrDefault(Object key, Object defaultValue) {
        return super.getOrDefault(normalizeKey(key), defaultValue);
    }

    @Override // 존재 확인도 키 변환
    public boolean containsKey(Object key) {
        return super.containsKey(normalizeKey(key));
    }

    @Override // 삭제도 키 변환
    public Object remove(Object key) {
        return super.remove(normalizeKey(key));
    }

    /** 체이닝 저장: new CamelHashMap().set("a", 1).set("b", 2) */
    public CamelHashMap set(String key, Object value) {
        put(key, value);
        return this;
    }

    /** 문자열 값 (없으면 null). */
    public String getString(String key) {
        return MapUtils.getString(this, key);
    }

    /** 문자열 값 (null·공백이면 기본값). */
    public String getString(String key, String defaultValue) {
        return MapUtils.getString(this, key, defaultValue);
    }

    /** 정수 값. 없거나 숫자가 아니거나 소수면 null. Number·"1,234" 문자열 모두 지원. */
    public Long getLong(String key) {
        BigDecimal decimal = NumberUtils.toBigDecimal(get(key));
        if (decimal == null) {
            return null;
        }
        try {
            return decimal.longValueExact();
        } catch (ArithmeticException e) {
            // 소수·범위 초과 → 변환 불가로 판단
            return null;
        }
    }

    /** 정수 값 (변환 불가면 기본값). */
    public long getLong(String key, long defaultValue) {
        return MapUtils.getLong(this, key, defaultValue);
    }

    /** int 값. 없거나 변환 불가·범위 초과면 null. */
    public Integer getInteger(String key) {
        Long value = getLong(key);
        if (value == null || value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            return null;
        }
        return value.intValue();
    }

    /** int 값 (변환 불가면 기본값). */
    public int getInt(String key, int defaultValue) {
        return MapUtils.getInt(this, key, defaultValue);
    }

    /** 금액·소수 값 (변환 불가면 null). */
    public BigDecimal getBigDecimal(String key) {
        return MapUtils.getBigDecimal(this, key);
    }

    /**
     * 메소드명 : getLocalDateTime
     * 하는 일  : 일시 값을 LocalDateTime 으로 꺼낸다. JDBC 드라이버마다 다른 반환 타입을 모두 처리한다.
     * @param key 키
     * @return 일시 (없거나 변환 불가면 null)
     */
    public LocalDateTime getLocalDateTime(String key) {
        Object value = get(key);
        // [주의] Map 결과는 드라이버가 정한 타입 그대로 담긴다: MariaDB DATETIME → LocalDateTime 또는 Timestamp, H2 → LocalDateTime
        if (value instanceof LocalDateTime dateTime) {
            return dateTime;
        }
        if (value instanceof Timestamp timestamp) {
            return timestamp.toLocalDateTime();
        }
        // [주의] java.sql.Date 는 toInstant() 호출 시 예외가 나므로 java.util.Date 보다 먼저 처리한다
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate().atStartOfDay();
        }
        if (value instanceof LocalDate localDate) {
            return localDate.atStartOfDay();
        }
        if (value instanceof Date date) {
            return DateTimeUtils.toLocalDateTime(date);
        }
        return value == null ? null : DateTimeUtils.parseDateTime(value.toString()).orElse(null);
    }

    /** 날짜 값 (DATE·DATETIME·yyyyMMdd 문자열 지원, 없거나 변환 불가면 null). */
    public LocalDate getLocalDate(String key) {
        Object value = get(key);
        if (value instanceof LocalDate date) {
            return date;
        }
        if (value instanceof java.sql.Date sqlDate) {
            return sqlDate.toLocalDate();
        }
        LocalDateTime dateTime = getLocalDateTime(key);
        if (dateTime != null) {
            return dateTime.toLocalDate();
        }
        return value == null ? null : DateTimeUtils.parseDate(value.toString()).orElse(null);
    }

    /** 참/거짓. 값이 없으면 null, "Y"·"TRUE"·"1"·Boolean.TRUE 면 true, 그 외 false. */
    public Boolean getBoolean(String key) {
        return get(key) == null ? null : MapUtils.getYn(this, key);
    }

    // [변경 2026.11.12] 신규: 트리 children 처럼 값이 List<CamelHashMap> 인 키를 형 변환 경고 없이 꺼낸다
    /** 하위 목록. 값이 List 가 아니면 빈 목록, Map 원소는 CamelHashMap 으로 변환한다. */
    public List<CamelHashMap> getMapList(String key) {
        if (!(get(key) instanceof List<?> list)) {
            return List.of();
        }
        return list.stream()
                .filter(Map.class::isInstance)
                .map(item -> item instanceof CamelHashMap camel ? camel : copyOf((Map<?, ?>) item))
                .toList();
    }

    /** 키 타입을 모르는 Map → CamelHashMap (Map<?, ?> 형 변환이라 unchecked 경고가 없다). */
    private static CamelHashMap copyOf(Map<?, ?> source) {
        CamelHashMap target = new CamelHashMap();
        source.forEach((key, value) -> target.put(String.valueOf(key), value));
        return target;
    }

    private static Object normalizeKey(Object key) {
        return key instanceof String strKey ? normalize(strKey) : key;
    }

    private static String normalize(String key) {
        return StringUtils.snakeToCamel(key);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 키 camelCase 정규화 Map. 데이터 흐름: DB 컬럼(USER_NM) → MyBatis put → userNm 저장 → getString("userNm"/"USER_NM").
 * - 개선 포인트(ACRS 원본 대비) :
 *   1) putAll·putIfAbsent·getOrDefault·containsKey·remove 도 키 변환 (원본은 put/get 만 변환 → from(), containsKey 오동작)
 *   2) 대문자 단일 컬럼(CNT) → cnt, 이미 camelCase(userName)는 유지 (StringUtils.snakeToCamel 재사용)
 *   3) getBoolean 이 "Y" 를 true 로 인식 (원본 Boolean.parseBoolean 은 "Y" 를 false 로 처리)
 *   4) 숫자 변환은 NumberUtils 재사용: "1,234" 지원, 소수를 정수로 잘라 버리지 않음
 * - [주의] "user_id" 와 "userId" 는 같은 키다. 두 컬럼명이 camelCase 로 같아지면 뒤에 넣은 값이 앞 값을 덮어쓴다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 상속과 재정의(@Override) : HashMap 의 동작은 그대로 쓰고, 키를 넣고 꺼내는 메서드만 바꿔 원하는 규칙을 추가한다.
 * 2) Generic(HashMap<String, Object>) : 키는 String, 값은 어떤 타입이든 담는다. 꺼낼 때 타입이 보장되지 않으므로 getLong 같은 변환 메서드를 쓴다.
 * ============================================================================
 */
