package com.ruda.wcp.global.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;

import org.apache.commons.lang3.StringUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.FormatUtils
 * 프로그램 목적: 전화번호·사업자번호·법인번호·금액을 화면·문서 표시 형식으로 바꾼다.
 *  - 업무 설명: DB 에는 숫자만 저장하고, 표시할 때 하이픈·콤마를 붙인다. 형식이 맞지 않으면 원본을 그대로 돌려준다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 전화번호 하이픈(02·0xx·050x·15xx)  2) 사업자·법인번호 하이픈  3) 금액 콤마
 * 코딩 순서 : ① 숫자만 추출 → ② 길이·접두어 판단 → ③ 위치에 하이픈 삽입
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 화면·문서 표시용 국내 형식 변환. 형식에 맞지 않는 값은 원본을 그대로 돌려준다.
 * <pre>
 * formatPhone("0212345678")    → "02-1234-5678"
 * formatPhone("01012345678")   → "010-1234-5678"
 * formatPhone("15881234")      → "1588-1234"
 * formatBizNo("2208162517")    → "220-81-62517"
 * formatCorpNo("1101111234567") → "110111-1234567"
 * formatAmount(1234567)        → "1,234,567"
 * </pre>
 * 날짜 형식은 {@link DateTimeUtils}, 숫자만 추출은 commons-lang3 {@code StringUtils.getDigits} 를 사용한다.
 */
public final class FormatUtils {

    private static final String SEOUL_AREA_CODE = "02";
    private static final String SAFE_NUMBER_PREFIX = "050";
    private static final String AMOUNT_PATTERN = "#,##0.##########";

    private FormatUtils() {
    }

    /** 전화번호 하이픈 형식 (서울 02, 휴대·지역 0xx, 안심 050x, 대표번호 15xx). */
    public static String formatPhone(String value) {
        if (StringUtils.isBlank(value)) {
            return value;
        }
        String d = StringUtils.getDigits(value);
        int len = d.length();
        if (d.startsWith(SEOUL_AREA_CODE) && (len == 9 || len == 10)) {
            return join(d, 2, len - 4);
        }
        if (len == 8 && !d.startsWith("0")) {
            return join(d, 4);
        }
        if (d.startsWith(SAFE_NUMBER_PREFIX) && (len == 11 || len == 12)) {
            return join(d, 4, len - 4);
        }
        if (d.startsWith("0") && (len == 10 || len == 11)) {
            return join(d, 3, len - 4);
        }
        return value;
    }

    /** 사업자등록번호 000-00-00000. */
    public static String formatBizNo(String value) {
        String d = StringUtils.defaultString(StringUtils.getDigits(value));
        return d.length() == 10 ? join(d, 3, 5) : value;
    }

    /** 법인등록번호 000000-0000000. */
    public static String formatCorpNo(String value) {
        String d = StringUtils.defaultString(StringUtils.getDigits(value));
        return d.length() == 13 ? join(d, 6) : value;
    }

    /** 금액 천 단위 콤마. */
    public static String formatAmount(long amount) {
        return String.format("%,d", amount);
    }

    /** 금액 천 단위 콤마 (소수 그대로, 끝자리 0 제거). null 이면 null. */
    public static String formatAmount(BigDecimal amount) {
        // DecimalFormat 은 스레드 안전하지 않으므로 호출마다 생성
        return amount == null ? null : new DecimalFormat(AMOUNT_PATTERN).format(amount);
    }

    private static String join(String digits, int... cuts) {
        StringBuilder sb = new StringBuilder(digits.length() + cuts.length);
        int start = 0;
        for (int cut : cuts) {
            sb.append(digits, start, cut).append('-');
            start = cut;
        }
        return sb.append(digits.substring(start)).toString();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 전화번호 하이픈(02·0xx·050x·15xx)  2) 사업자·법인번호 하이픈  3) 금액 콤마
 * - 데이터 흐름 : 원본 문자열 → 숫자 추출 → 자릿수 규칙 → 표시 문자열.
 * - 개선 포인트 : 형식 검증은 KoreanValidationUtils, 날짜 표시는 DateTimeUtils 를 사용한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 표시 형식과 저장 형식 분리 : 검색·비교가 쉬운 숫자만 저장하고, 화면에 보일 때만 형식을 입힌다.
 * 2) 스레드 안전(DecimalFormat) : DecimalFormat 은 여러 요청이 동시에 쓰면 값이 섞일 수 있어 static 공유하지 않고 매번 만든다.
 * ============================================================================
 */
