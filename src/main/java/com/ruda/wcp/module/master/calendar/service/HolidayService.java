package com.ruda.wcp.module.master.calendar.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.module.master.calendar.dto.request.HolidaySearchRequest;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.master.calendar.dto.response.HolidayResponses;
import com.ruda.wcp.module.master.calendar.mapper.CalendarMapper;
import com.ruda.wcp.module.master.calendar.model.BusinessCalendar;
import com.ruda.wcp.module.system.application.service.ApplicationService;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/** 시스템 업무 달력을 읽어 연간 휴일·마감일과 영업일 계산 결과를 제공한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HolidayService {

    private static final int MAX_CALCULATION_DAYS = 1096;
    private static final Set<DayOfWeek> WEEKENDS = EnumSet.of(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);

    private final CalendarMapper calendarMapper;
    private final ApplicationService applicationService;
    private final AdministratorChecker administratorChecker;

    public PageResponse<HolidayResponses.Holiday> getHolidays(HolidaySearchRequest condition) {
        List<HolidayResponses.Holiday> matches = findHolidays(condition);
        List<HolidayResponses.Holiday> page = matches.stream()
                .skip(condition.getOffset()).limit(condition.getSize()).toList();
        return PageResponse.of(page, matches.size(), condition);
    }

    public ExportFile export(HolidaySearchRequest condition) {
        List<HolidayResponses.Holiday> rows = findHolidays(condition);
        if (rows.size() > 10_000) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return ExcelUtils.toExportFile("holidays.xlsx", "휴일", List.of(
                new ExcelColumn<>("일자", row -> row.holidayDate().toString()),
                new ExcelColumn<>("휴일명", HolidayResponses.Holiday::holidayNm),
                new ExcelColumn<>("종류", HolidayResponses.Holiday::holidayTypeCode)), rows);
    }

    public List<HolidayResponses.Day> getCloseDays(Long sysId, int year) {
        LocalDate from = LocalDate.of(year, 1, 1);
        return loadCalendar(sysId, from, from.plusYears(1).minusDays(1)).days().stream()
                .filter(day -> "CLOSE".equals(day.kind())).toList();
    }

    public List<CloseDate> previewCloseDays(Long sysId, int year, CloseRule rule, int value) {
        LocalDate from = LocalDate.of(year, 1, 1);
        List<CloseDate> dates = new ArrayList<>();
        var calculator = new CloseDayRuleCalculator(loadCalendar(sysId, from.minusMonths(1),
                from.plusYears(1).plusMonths(1).minusDays(1)).calculator());
        try {
            for (int month = 1; month <= 12; month++) {
                YearMonth period = YearMonth.of(year, month);
                LocalDate date = switch (rule) {
                    case LAST_BIZDAY -> calculator.lastBusinessDayMinus(period, value);
                    case NTH_BIZDAY -> calculator.nthBusinessDayOfNextMonth(period, value);
                    case FIXED_DAY -> calculator.fixedDayOrPrevious(period, value);
                };
                dates.add(new CloseDate(period.toString(), date));
            }
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return dates;
    }

    public enum CloseRule { LAST_BIZDAY, NTH_BIZDAY, FIXED_DAY }
    public record CloseDate(String yearMonth, LocalDate closeDate) {}

    List<HolidayResponses.Holiday> findHolidays(HolidaySearchRequest condition) {
        requireCalendarAccess(condition.getSysId());
        int year = condition.getYear() == null ? DateTimeUtils.today().getYear() : condition.getYear();
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to = from.plusYears(1).minusDays(1);
        String keyword = condition.getHolidayName();
        List<HolidayResponses.Holiday> matches = new ArrayList<>();
        for (BusinessCalendar entry : calendarMapper.selectCalendarPeriod(condition.getSysId(), from, to)) {
            String type = holidayType(entry.getCalTypeCode());
            if (type == null || (condition.getHolidayTypeCode() != null && !type.equals(condition.getHolidayTypeCode()))
                    || (keyword != null && !entry.getCalNm().contains(keyword))) {
                continue;
            }
            for (DateRange occurrence : occurrences(entry, from, to)) {
                occurrence.from().datesUntil(occurrence.to().plusDays(1)).forEach(date ->
                        matches.add(new HolidayResponses.Holiday(entry.getCalId(), date, entry.getCalNm(), type,
                                "WORKDAY".equals(type) ? YesNo.Y : YesNo.N, entry.getRemark(), entry.getUpdatedAt())));
            }
        }
        matches.sort(Comparator.comparing(HolidayResponses.Holiday::holidayDate)
                .thenComparing(HolidayResponses.Holiday::holidayId));
        return matches;
    }

    public HolidayResponses.CalendarView getCalendar(Long sysId, int year) {
        LocalDate from = LocalDate.of(year, 1, 1);
        LocalDate to = from.plusYears(1).minusDays(1);
        CalendarData data = loadCalendar(sysId, from, to);
        List<HolidayResponses.Month> months = new ArrayList<>();
        for (int month = 1; month <= 12; month++) {
            YearMonth period = YearMonth.of(year, month);
            long closeCount = data.days().stream()
                    .filter(day -> "CLOSE".equals(day.kind()) && YearMonth.from(day.date()).equals(period)).count();
            months.add(new HolidayResponses.Month(period.toString().replace("-", ""),
                    data.calculator().count(period.atDay(1), period.atEndOfMonth()), closeCount));
        }
        long holidays = data.days().stream().filter(day -> "HOLIDAY".equals(day.kind()))
                .map(HolidayResponses.Day::date).distinct().count();
        long weekdayHolidays = data.days().stream().filter(day -> "HOLIDAY".equals(day.kind()))
                .map(HolidayResponses.Day::date).filter(day -> !WEEKENDS.contains(day.getDayOfWeek())).distinct().count();
        var summary = new HolidayResponses.Summary(holidays, weekdayHolidays, data.calculator().count(from, to), months);
        return new HolidayResponses.CalendarView(List.of("SAT", "SUN"), data.days(), summary);
    }

    public HolidayResponses.DateCheck checkDate(Long sysId, LocalDate date) {
        requireSupportedDate(date);
        CalendarData data = loadCalendar(sysId, date, date);
        return new HolidayResponses.DateCheck(date, data.calculator().isBusinessDay(date), data.days());
    }

    public HolidayResponses.Calculation count(Long sysId, LocalDate from, LocalDate to) {
        requireSupportedDate(from);
        requireSupportedDate(to);
        if (!DateTimeUtils.isValidPeriod(from, to, MAX_CALCULATION_DAYS)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        CalendarData data = loadCalendar(sysId, from, to);
        return calculation("COUNT", null, null, null, data.calculator().count(from, to), data, from, to);
    }

    public HolidayResponses.Calculation add(Long sysId, LocalDate baseDate, Integer n) {
        requireSupportedDate(baseDate);
        if (n == null || n < 1 || n > 260) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        LocalDate until = baseDate.plusDays(MAX_CALCULATION_DAYS);
        CalendarData data = loadCalendar(sysId, baseDate.plusDays(1), until);
        LocalDate result;
        try {
            result = data.calculator().add(baseDate, n, until);
        } catch (IllegalArgumentException error) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return calculation("ADD", baseDate, n, result, null, data, baseDate.plusDays(1), result);
    }

    private void requireSupportedDate(LocalDate date) {
        if (date == null || date.getYear() < 1900 || date.getYear() > 2100) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    private HolidayResponses.Calculation calculation(String mode, LocalDate baseDate, Integer n, LocalDate result,
            Integer count, CalendarData data, LocalDate from, LocalDate to) {
        List<LocalDate> excluded = from.datesUntil(to.plusDays(1)).filter(date -> !data.calculator().isBusinessDay(date)).toList();
        List<LocalDate> workdays = data.days().stream()
                .filter(day -> "WORKDAY".equals(day.kind()) && !day.date().isBefore(from) && !day.date().isAfter(to))
                .map(HolidayResponses.Day::date).distinct().toList();
        return new HolidayResponses.Calculation(mode, baseDate, n, result, count, excluded, workdays);
    }

    /** [2 단계] 반복 일정을 실제 날짜로 펼치고 휴일과 근무 예외를 계산기에 전달한다. */
    private CalendarData loadCalendar(Long sysId, LocalDate from, LocalDate to) {
        requireCalendarAccess(sysId);
        List<HolidayResponses.Day> days = new ArrayList<>();
        for (BusinessCalendar schedule : calendarMapper.selectCalendarPeriod(sysId, from, to)) {
            String kind = holidayType(schedule.getCalTypeCode()) == null ? "CLOSE"
                    : "WORKDAY".equals(schedule.getCalTypeCode()) ? "WORKDAY" : "HOLIDAY";
            for (DateRange occurrence : occurrences(schedule, from, to)) {
                occurrence.from().datesUntil(occurrence.to().plusDays(1)).forEach(date ->
                        days.add(new HolidayResponses.Day(date, kind, schedule.getCalNm())));
            }
        }
        days.sort(Comparator.comparing(HolidayResponses.Day::date));
        Map<LocalDate, Boolean> workOverrides = new HashMap<>();
        for (HolidayResponses.Day day : days) {
            if ("WORKDAY".equals(day.kind())) {
                workOverrides.put(day.date(), true);
            } else if ("HOLIDAY".equals(day.kind())) {
                workOverrides.putIfAbsent(day.date(), false);
            }
        }
        return new CalendarData(days, new BusinessDayCalculator(WEEKENDS, workOverrides));
    }

    private List<DateRange> occurrences(BusinessCalendar schedule, LocalDate from, LocalDate to) {
        LocalDate start = schedule.getStartDate();
        LocalDate end = schedule.getEndDate();
        if (!YesNo.Y.equals(schedule.getRepeatYn())) {
            return List.of(overlap(start, end, from, to));
        }
        List<DateRange> ranges = new ArrayList<>();
        long duration = ChronoUnit.DAYS.between(start, end);
        int firstYear = Math.max(start.getYear(), from.minusDays(duration).getYear());
        for (int year = firstYear; year <= to.getYear(); year++) {
            LocalDate occurrence = start.withYear(year);
            DateRange range = overlap(occurrence, occurrence.plusDays(duration), from, to);
            if (!range.from().isAfter(range.to())) {
                ranges.add(range);
            }
        }
        return ranges;
    }

    private DateRange overlap(LocalDate start, LocalDate end, LocalDate from, LocalDate to) {
        return new DateRange(start.isBefore(from) ? from : start, end.isAfter(to) ? to : end);
    }

    private String holidayType(String calendarType) {
        return switch (calendarType) {
            case "LEGAL_HOLIDAY" -> "LEGAL";
            case "TEMPORARY_HOLIDAY" -> "TEMP";
            case "HOLIDAY" -> "COMPANY";
            case "SUBST", "WORKDAY" -> calendarType;
            default -> null;
        };
    }

    private void requireCalendarAccess(Long sysId) {
        administratorChecker.requireAdministrator();
        if (sysId == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        applicationService.requireSystem(sysId);
    }

    private record DateRange(LocalDate from, LocalDate to) {}

    private record CalendarData(List<HolidayResponses.Day> days, BusinessDayCalculator calculator) {}
}
