package com.ruda.wcp.global.util;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.AmountUtils
 * 프로그램 목적: 계약서·영수증에 쓰는 한글 금액 표기와 원 단위 절사를 공통 제공한다.
 *  - 업무 설명: 금액 표기(일금 ○○원정)는 위변조 방지를 위해 숫자와 한글을 함께 쓰는 국내 문서 관행이다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 숫자 → 한글 금액  2) 일금 ○○원정 문구  3) 단위 미만 절사
 * 코딩 순서 : ① 단위 배열 → ② 만 단위로 나눠 변환 → ③ 절사
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 금액 유틸 (계약서·영수증 한글 금액 표기, 원 단위 절사).
 * <pre>
 * toKorean(1230000)       → "일백이십삼만"
 * toKoreanText(1230000)   → "일금 일백이십삼만원정"
 * truncate(12345, 10)     → 12340  (10원 미만 절사)
 * </pre>
 * 부가세 계산·반올림 방식처럼 업무마다 다른 규칙은 해당 업무 모듈에 둔다.
 */
public final class AmountUtils {

    private static final String[] DIGITS = {"", "일", "이", "삼", "사", "오", "육", "칠", "팔", "구"};
    private static final String[] SMALL_UNITS = {"", "십", "백", "천"};
    private static final int[] SMALL_DIVISORS = {1, 10, 100, 1000};
    private static final String[] LARGE_UNITS = {"", "만", "억", "조", "경"};
    private static final long TEN_THOUSAND = 10_000L;
    private static final String ZERO = "영";

    private AmountUtils() {
    }

    /** 숫자 → 한글 금액 (일십·일백·일천처럼 '일'을 생략하지 않는 계약서 표기). 음수는 허용하지 않는다. */
    public static String toKorean(long amount) {
        if (amount < 0) {
            throw new IllegalArgumentException("금액은 0 이상이어야 합니다.");
        }
        if (amount == 0) {
            return ZERO;
        }
        StringBuilder result = new StringBuilder();
        long remain = amount;
        int unitIndex = 0;
        while (remain > 0) {
            int group = (int) (remain % TEN_THOUSAND);
            if (group > 0) {
                result.insert(0, groupToKorean(group) + LARGE_UNITS[unitIndex]);
            }
            remain /= TEN_THOUSAND;
            unitIndex++;
        }
        return result.toString();
    }

    /** "일금 ○○원정" 형식. */
    public static String toKoreanText(long amount) {
        return "일금 " + toKorean(amount) + "원정";
    }

    /** unit(10, 100, 1000 …) 미만 절사. unit 은 1 이상. */
    public static long truncate(long amount, long unit) {
        if (unit < 1) {
            throw new IllegalArgumentException("절사 단위는 1 이상이어야 합니다.");
        }
        return amount - amount % unit;
    }

    private static String groupToKorean(int group) {
        StringBuilder sb = new StringBuilder();
        int remain = group;
        for (int i = SMALL_UNITS.length - 1; i >= 0; i--) {
            int divisor = SMALL_DIVISORS[i];
            int digit = remain / divisor;
            if (digit > 0) {
                sb.append(DIGITS[digit]).append(SMALL_UNITS[i]);
            }
            remain %= divisor;
        }
        return sb.toString();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 숫자 → 한글 금액  2) 일금 ○○원정 문구  3) 단위 미만 절사
 * - 데이터 흐름 : 만 단위(4자리)씩 끊어 한글로 바꾼 뒤 만·억·조·경을 붙인다.
 * - 개선 포인트 : 부가세 반올림 등 업무마다 다른 계산은 업무 모듈에 둔다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 만 단위 그룹 : 한국어 숫자는 4자리(만)마다 단위가 바뀐다. 그래서 10,000 으로 나눈 나머지를 그룹으로 처리한다.
 * 2) long 범위 : long 최대값은 약 922경. 금액이 그 이상이면 BigDecimal 을 써야 한다.
 * ============================================================================
 */
