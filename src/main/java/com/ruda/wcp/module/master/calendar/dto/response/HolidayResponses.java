package com.ruda.wcp.module.master.calendar.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** 연간 달력 및 영업일 계산에 표시하는 데이터. */
public final class HolidayResponses {
    private HolidayResponses() {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CalendarView(List<String> weekendDays, List<Day> days, Summary summary) {}

    public record Day(LocalDate date, String kind, String name) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Holiday(Long holidayId, LocalDate holidayDate, String holidayNm, String holidayTypeCode,
            String workYn, String remark, LocalDateTime version) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(long holidayCnt, long weekdayHolidayCnt, int bizDayCnt, List<Month> months) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Month(String ym, int bizDayCnt, long closeCnt) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DateCheck(LocalDate date, boolean businessDay, List<Day> schedules) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Calculation(String mode, LocalDate baseDate, Integer n, LocalDate resultDate, Integer bizDayCnt,
            List<LocalDate> excluded, List<LocalDate> includedWorkdays) {}
}
