package com.ruda.wcp.global.util;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.commons.text.CaseUtils;
import org.owasp.encoder.Encode;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.StringUtils
 * 프로그램 목적: commons-lang3 에 없는 문자열 처리(nvl, 표기 변환, 분리, 태그 제거, HTML·로그 안전 처리)를 제공한다.
 *  - 업무 설명: 일반 기능은 commons-lang3 StringUtils 를 바로 쓴다(같은 이름 - import 주의). 클래스 설명의 대응표를 참고한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) nvl·snake↔camel·splitToList  2) stripTags·escapeHtmlWithBr  3) sanitizeForLog
 * 코딩 순서 : ① 대응표 확인(중복 구현 금지) → ② 정규식 상수 → ③ null 안전 메서드
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 문자열 유틸 (commons-lang3 에 없는 기능만 둔다). 일반 기능은 commons-lang3 {@code StringUtils} 를 바로 사용한다.
 * <pre>
 * [commons-lang3 대응표 - 새로 만들지 말 것]
 * nvl(str, def)        → StringUtils.defaultString(str, def) / defaultIfBlank(str, def)
 * isEmpty / isBlank    → StringUtils.isEmpty / isBlank / isAnyBlank / isAllBlank
 * lpad / rpad          → StringUtils.leftPad / rightPad
 * 말줄임               → StringUtils.abbreviate(str, 20)
 * 숫자만 추출          → StringUtils.getDigits(str)
 * 왼쪽 n자 / 오른쪽 n자 → StringUtils.left / right
 *
 * [이 클래스]
 * nvl(obj, "-")                      → 객체 null·공백 문자열이면 기본값
 * snakeToCamel("USER_ID")            → "userId"
 * camelToSnake("userId")             → "user_id"
 * splitToList(" A, B,,C ", ",")      → [A, B, C]
 * stripTags("&lt;b&gt;굵게&lt;/b&gt;")      → "굵게"  (미리보기·검색용, XSS 방어용 아님)
 * escapeHtmlWithBr("a&lt;b\nc")         → "a&amp;lt;b&lt;br&gt;c"
 * sanitizeForLog("a\r\nb")           → "a  b"  (로그 위조 방지)
 * </pre>
 */
public final class StringUtils {

    private static final Pattern TAG = Pattern.compile("<[^>]{0,1000}>");
    private static final Pattern CAMEL_BOUNDARY = Pattern.compile("([a-z0-9])([A-Z])");
    private static final Pattern LINE_BREAK = Pattern.compile("\r\n|\r|\n");
    private static final Pattern CONTROL = Pattern.compile("\\p{Cntrl}");
    private static final char UNDERSCORE = '_';
    private static final String BR = "<br>";

    private StringUtils() {
    }

    /** 객체를 문자열로. null 이거나 공백 문자열이면 기본값. */
    public static String nvl(Object value, String defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        return org.apache.commons.lang3.StringUtils.defaultIfBlank(value.toString(), defaultValue);
    }

    /** 검색어를 소문자 LIKE 패턴으로 변환한다. 빈 값은 null이며 %, _, 백슬래시는 이스케이프한다. */
    public static String toLikePattern(String keyword) {
        String word = org.apache.commons.lang3.StringUtils.trimToNull(keyword);
        return word == null ? null : "%" + word.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }

    /**
     * USER_ID / user_id → userId (DB 컬럼명 → 필드명).
     * 밑줄이 없으면: 전부 대문자(H2·Oracle 컬럼 라벨 예: CNT)는 소문자로, 이미 camelCase(userName)면 그대로 둔다.
     */
    public static String snakeToCamel(String value) {
        if (org.apache.commons.lang3.StringUtils.isBlank(value)) {
            return value;
        }
        if (value.indexOf(UNDERSCORE) < 0) {
            return value.equals(value.toUpperCase()) ? value.toLowerCase() : value;
        }
        return CaseUtils.toCamelCase(value.toLowerCase(), false, UNDERSCORE);
    }

    /** userId → user_id (필드명 → DB 컬럼명). */
    public static String camelToSnake(String value) {
        if (org.apache.commons.lang3.StringUtils.isBlank(value)) {
            return value;
        }
        return CAMEL_BOUNDARY.matcher(value).replaceAll("$1_$2").toLowerCase();
    }

    /** 구분자로 나눈 뒤 앞뒤 공백 제거, 빈 값 제외. null 이면 빈 목록. */
    public static List<String> splitToList(String value, String delimiter) {
        if (org.apache.commons.lang3.StringUtils.isBlank(value)) {
            return List.of();
        }
        return Arrays.stream(org.apache.commons.lang3.StringUtils.splitByWholeSeparator(value, delimiter))
                .map(String::trim)
                .filter(org.apache.commons.lang3.StringUtils::isNotEmpty)
                .toList();
    }

    /**
     * HTML 태그 제거 (게시글 미리보기·검색 색인용).
     * XSS 방어 목적이 아니다 → 출력 시에는 반드시 이스케이프(OWASP Encoder)한다.
     */
    public static String stripTags(String value) {
        return value == null ? null : TAG.matcher(value).replaceAll("");
    }

    /** HTML 이스케이프 후 줄바꿈을 &lt;br&gt; 로 (서버에서 HTML 을 만들어야 할 때만, 예: 메일 본문). */
    public static String escapeHtmlWithBr(String value) {
        return value == null ? null : LINE_BREAK.matcher(Encode.forHtml(value)).replaceAll(BR);
    }

    /** 로그 출력용: CR·LF 등 제어 문자를 공백으로 (로그 위조 방지). 개인정보는 MaskingUtils 로 먼저 마스킹한다. */
    public static String sanitizeForLog(String value) {
        return value == null ? null : CONTROL.matcher(value).replaceAll(" ");
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) nvl·snake↔camel·splitToList  2) stripTags·escapeHtmlWithBr  3) sanitizeForLog
 * - 데이터 흐름 : 입력 문자열 → (정규식·commons-text·OWASP Encoder) → 결과 문자열.
 * - 개선 포인트 : XSS 방어는 출력 시 이스케이프(OWASP Encoder)로 한다. stripTags 는 방어용이 아니다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 같은 이름 클래스 : org.apache.commons.lang3.StringUtils 와 이름이 같다. 같은 파일에서 둘 다 쓰면 하나는 전체 이름으로 적는다.
 * 2) 로그 위조(Log Injection) : 입력값의 줄바꿈(CR·LF)으로 가짜 로그 줄을 만들 수 있다. 로그에 쓰기 전 제어 문자를 지운다.
 * ============================================================================
 */
