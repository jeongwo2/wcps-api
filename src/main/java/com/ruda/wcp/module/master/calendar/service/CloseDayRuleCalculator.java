package com.ruda.wcp.module.master.calendar.service;

import java.time.LocalDate;
import java.time.YearMonth;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.service.CloseDayRuleCalculator
 * 프로그램 목적: 휴일 저장 방식과 독립적으로 월별 업무 마감일의 규칙 계산일을 구한다.
 *  - 업무 설명: 계산일만 반환하며 확정된 실제 마감일은 자동으로 변경하지 않는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 말일 기준 이전 영업일, 익월 n번째 영업일, 고정일의 앞 영업일
 * 코딩 순서 : 기준월·규칙값 검증 → 영업일 계산기 호출 → 규칙 계산일 반환
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class CloseDayRuleCalculator {

    private final BusinessDayCalculator businessDays;

    /** 같은 휴일 집합으로 마감일 규칙과 화면 영업일 계산을 수행한다. */
    public CloseDayRuleCalculator(BusinessDayCalculator businessDays) {
        this.businessDays = businessDays;
    }

    /**
     * 메소드명 : lastBusinessDayMinus
     * 하는 일  : 기준월의 마지막 영업일에서 지정한 수만큼 앞선 영업일을 구한다.
     * @param month 기준월
     * @param offset 마지막 영업일에서 앞으로 이동할 영업일 수
     * @return 규칙 계산일
     */
    public LocalDate lastBusinessDayMinus(YearMonth month, int offset) {
        if (month == null || offset < 0 || offset > 20) {
            throw new IllegalArgumentException("말일 기준 이동 범위는 0~20영업일입니다.");
        }
        LocalDate date = previousOrSame(month.atEndOfMonth());
        for (int i = 0; i < offset; i++) {
            date = previousOrSame(date.minusDays(1));
        }
        return date;
    }

    /**
     * 메소드명 : nthBusinessDayOfNextMonth
     * 하는 일  : 근태 마감처럼 기준월 다음 달의 n번째 영업일을 구한다.
     * @param month 기준월
     * @param n 익월 영업일 순번
     * @return 규칙 계산일
     */
    public LocalDate nthBusinessDayOfNextMonth(YearMonth month, int n) {
        if (month == null || n < 1 || n > 20) {
            throw new IllegalArgumentException("익월 영업일 순번은 1~20입니다.");
        }
        return businessDays.add(month.plusMonths(1).atDay(1).minusDays(1), n);
    }

    /**
     * 메소드명 : fixedDayOrPrevious
     * 하는 일  : 고정일이 비영업일이면 그보다 앞선 가장 가까운 영업일을 구한다.
     * @param month 기준월
     * @param day 고정 일자
     * @return 규칙 계산일
     */
    public LocalDate fixedDayOrPrevious(YearMonth month, int day) {
        if (month == null || day < 1 || day > month.lengthOfMonth()) {
            throw new IllegalArgumentException("기준월에 존재하는 날짜를 입력해 주세요.");
        }
        return previousOrSame(month.atDay(day));
    }

    private LocalDate previousOrSame(LocalDate date) {
        while (!businessDays.isBusinessDay(date)) {
            date = date.minusDays(1);
        }
        return date;
    }
}

/* ============================================================================
 * [코드 리뷰] 세 가지 마감일 규칙의 계산일만 반환한다. 확정 여부와 저장은 상위 서비스가 판단한다.
 * [초보자 핵심 개념 2가지]
 * 1) YearMonth는 월의 실제 마지막 날을 알려 주므로 윤년을 별도로 계산하지 않는다.
 * 2) 같은 BusinessDayCalculator를 사용해야 휴가·마감일의 영업일 판정이 일치한다.
 * ============================================================================
 */
