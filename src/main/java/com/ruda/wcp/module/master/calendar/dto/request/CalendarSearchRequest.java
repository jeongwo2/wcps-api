package com.ruda.wcp.module.master.calendar.dto.request;

import java.time.LocalDate;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import com.ruda.wcp.module.master.calendar.CalendarPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.dto.request.CalendarSearchRequest
 * 프로그램 목적: 공휴일 검색 조건. 정렬은 시작일 최신순 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class CalendarSearchRequest extends PageCondition {

    @Size(max = 100)
    private String name; // 일정명 부분 일치

    @Pattern(regexp = CalendarPatterns.TYPE)
    private String calTypeCode;

    @Min(1900)
    @Max(2100)
    private Integer year;

    /**
     * 메소드명 : getYearStart
     * 하는 일  : YearStart 값을 돌려준다.
     * @return LocalDate
     */
    public LocalDate getYearStart() {
        return year == null ? null : LocalDate.of(year, 1, 1);
    }

    /**
     * 메소드명 : getNextYearStart
     * 하는 일  : NextYearStart 값을 돌려준다.
     * @return LocalDate
     */
    public LocalDate getNextYearStart() {
        return year == null ? null : LocalDate.of(year + 1, 1, 1);
    }
}
