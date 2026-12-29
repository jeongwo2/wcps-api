package com.ruda.wcp.module.master.calendar.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.service.BusinessDayCalculator
 * 프로그램 목적: 휴일 저장 방식과 독립적으로 영업일 판정과 날짜 이동을 한 규칙으로 계산한다.
 *  - 업무 설명: 주말 근무지정일과 평일 휴일은 기본 요일 판정보다 우선한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 영업일 판정, 기간 내 영업일 수, 기준일 이후 n번째 영업일
 * 코딩 순서 : 주말·일자별 예외 적재 → 날짜 판정 → 기간 합산 또는 날짜 이동
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class BusinessDayCalculator {

    private static final long MAX_PERIOD_DAYS = 1096;
    private static final int MAX_OFFSET = 260;

    private final Set<DayOfWeek> weekendDays;
    private final Map<LocalDate, Boolean> workOverrides;

    /**
     * 메소드명 : BusinessDayCalculator
     * 하는 일  : 원본 자료가 이후 변경되어도 한 번의 계산에서 같은 휴일 집합을 쓰도록 복사한다.
     * @param weekendDays 시스템의 주말 요일
     * @param workOverrides 일자별 근무 여부. true는 근무지정, false는 휴일
     */
    public BusinessDayCalculator(Set<DayOfWeek> weekendDays, Map<LocalDate, Boolean> workOverrides) {
        if (weekendDays == null || workOverrides == null || weekendDays.isEmpty()) {
            throw new IllegalArgumentException("주말 요일과 근무 여부가 필요합니다.");
        }
        this.weekendDays = Set.copyOf(weekendDays);
        this.workOverrides = Map.copyOf(workOverrides);
    }

    /** 명시적인 근무 여부가 있으면 주말 기본 규칙보다 우선한다. */
    public boolean isBusinessDay(LocalDate date) {
        Boolean override = workOverrides.get(date);
        return override != null ? override : !weekendDays.contains(date.getDayOfWeek());
    }

    /**
     * 메소드명 : count
     * 하는 일  : 휴가·근태 계산에서 경계 날짜가 빠지지 않도록 시작일과 종료일을 모두 센다.
     * @param from 시작일
     * @param to 종료일
     * @return 기간의 영업일 수
     */
    public int count(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from) || ChronoUnit.DAYS.between(from, to) > MAX_PERIOD_DAYS) {
            throw new IllegalArgumentException("영업일 계산 기간은 최대 3년입니다.");
        }
        int count = 0;
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            if (isBusinessDay(date)) {
                count++;
            }
        }
        return count;
    }

    /**
     * 메소드명 : add
     * 하는 일  : 결재 기한 계산에서 기준일을 제외하고 다음 날부터 n번째 영업일을 찾는다.
     * @param baseDate 기준일
     * @param n 이동할 영업일 수
     * @return n번째 영업일
     */
    public LocalDate add(LocalDate baseDate, int n) {
        return add(baseDate, n, LocalDate.MAX);
    }

    /** 저장소에서 확인한 마지막 날짜를 넘겨 계산하지 않는다. */
    public LocalDate add(LocalDate baseDate, int n, LocalDate availableUntil) {
        if (baseDate == null || n < 1 || n > MAX_OFFSET) {
            throw new IllegalArgumentException("영업일 이동 범위는 1~260일입니다.");
        }
        LocalDate date = baseDate;
        int remaining = n;
        while (remaining > 0) {
            if (!date.isBefore(availableUntil)) {
                throw new IllegalArgumentException("확인 가능한 기간 안에 요청한 영업일이 없습니다.");
            }
            date = date.plusDays(1);
            if (isBusinessDay(date)) {
                remaining--;
            }
        }
        return date;
    }
}

/* ============================================================================
 * [코드 리뷰] 날짜별 근무 예외를 우선해 영업일을 계산한다. 저장소 어댑터가 읽은 자료를 입력으로 받는다.
 * [초보자 핵심 개념 2가지]
 * 1) 불변 복사: Set.copyOf와 Map.copyOf로 계산 중 입력 변경을 막는다.
 * 2) 포함 경계: count는 양 끝 날짜를 세고 add는 기준일을 세지 않는다.
 * ============================================================================
 */
