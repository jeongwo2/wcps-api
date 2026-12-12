package com.ruda.wcp.global.util;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Collection;
import java.util.Objects;

import org.apache.commons.lang3.StringUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.NumberUtils
 * 프로그램 목적: Object·콤마 문자열의 숫자 변환과 null 안전 BigDecimal 계산을 공통 제공한다.
 *  - 업무 설명: MyBatis Map 결과·엑셀 업로드 값처럼 타입이 일정하지 않은 숫자를 안전하게 변환하고, 금액은 BigDecimal 로 계산한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) Object → BigDecimal·long·int  2) null 안전 합계·나누기·반올림  3) 비율(%)
 * 코딩 순서 : ① BigDecimal 변환 → ② 정확한 정수 변환(longValueExact) → ③ 계산
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 숫자 변환·계산 유틸. 문자열 → 숫자 단순 변환은 commons-lang3 {@code NumberUtils.toLong/toInt} 도 사용 가능하다.
 * 이 클래스는 Object 입력(MyBatis Map 결과 등), 천 단위 콤마 문자열, null 안전 BigDecimal 계산을 다룬다.
 * <pre>
 * toLong("1,234", 0L)            → 1234
 * toBigDecimal("1,234.5")        → 1234.5   (형식 오류면 null)
 * nvl(null)                      → BigDecimal.ZERO
 * sum(List.of(a, null, b))       → a + b
 * percent(1, 3, 2)               → 33.33    (전체가 0 이면 0)
 * round(new BigDecimal("1.235"), 2) → 1.24  (HALF_UP)
 * </pre>
 * 금액 계산은 double 대신 BigDecimal 을 사용한다.
 */
public final class NumberUtils {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final int DIVIDE_SCALE = 10;

    private NumberUtils() {
    }

    /** Object → BigDecimal. Number·숫자 문자열(콤마·공백 허용) 지원, 그 외·형식 오류는 null. */
    public static BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof BigInteger bigInteger) {
            // MariaDB BIGINT UNSIGNED 는 Map 결과에서 BigInteger 로 온다
            return new BigDecimal(bigInteger);
        }
        if (value instanceof Long || value instanceof Integer || value instanceof Short || value instanceof Byte) {
            return BigDecimal.valueOf(((Number) value).longValue());
        }
        String text = StringUtils.remove(value.toString(), ',').trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            // 형식 오류는 null 로 판단 (입력값은 로그에 남기지 않음)
            return null;
        }
    }

    /** Object → long. 변환 불가·소수 손실 없는 정수가 아니면 기본값. */
    public static long toLong(Object value, long defaultValue) {
        BigDecimal decimal = toBigDecimal(value);
        if (decimal == null) {
            return defaultValue;
        }
        try {
            return decimal.longValueExact();
        } catch (ArithmeticException e) {
            // 소수·범위 초과 → 기본값
            return defaultValue;
        }
    }

    /** Object → int. 변환 불가·정수가 아니면 기본값. */
    public static int toInt(Object value, int defaultValue) {
        long result = toLong(value, defaultValue);
        return result < Integer.MIN_VALUE || result > Integer.MAX_VALUE ? defaultValue : (int) result;
    }

    /** null → 0. */
    public static BigDecimal nvl(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /** null 을 제외한 합계. 빈 목록·null 이면 0. */
    public static BigDecimal sum(Collection<BigDecimal> values) {
        if (values == null) {
            return BigDecimal.ZERO;
        }
        return values.stream().filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** 반올림(HALF_UP). null 이면 null. */
    public static BigDecimal round(BigDecimal value, int scale) {
        return value == null ? null : value.setScale(scale, RoundingMode.HALF_UP);
    }

    /** 나누기 (0 으로 나누면 0, null 은 0 취급). 결과는 scale 자리 HALF_UP. */
    public static BigDecimal divide(BigDecimal dividend, BigDecimal divisor, int scale) {
        BigDecimal d = nvl(divisor);
        if (d.signum() == 0) {
            return BigDecimal.ZERO.setScale(scale);
        }
        return nvl(dividend).divide(d, scale, RoundingMode.HALF_UP);
    }

    /** 비율(%) = part / total × 100. total 이 0 이면 0. */
    public static BigDecimal percent(long part, long total, int scale) {
        if (total == 0) {
            return BigDecimal.ZERO.setScale(scale);
        }
        return BigDecimal.valueOf(part).multiply(HUNDRED)
                .divide(BigDecimal.valueOf(total), DIVIDE_SCALE, RoundingMode.HALF_UP)
                .setScale(scale, RoundingMode.HALF_UP);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) Object → BigDecimal·long·int  2) null 안전 합계·나누기·반올림  3) 비율(%)
 * - 데이터 흐름 : 입력 값 → BigDecimal → 계산 → 결과(0 나누기·null 은 0).
 * - 개선 포인트 : 단순 문자열 → 숫자는 commons-lang3 NumberUtils 도 사용 가능하다(같은 이름 - import 주의).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) BigDecimal : double 은 0.1 + 0.2 = 0.30000000000000004 처럼 오차가 생긴다. 금액은 반드시 BigDecimal 로 계산한다.
 * 2) longValueExact : 소수점이나 범위 초과가 있으면 예외를 낸다. 1.5 를 1 로 몰래 잘라 버리는 실수를 막는다.
 * ============================================================================
 */
