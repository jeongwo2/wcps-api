package com.ruda.wcp.global.util;

import java.time.DateTimeException;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.format.TextStyle;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalQuery;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;
import java.util.Locale;
import java.util.Optional;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.util.DateTimeUtils
 * 프로그램 목적: 한국 표준시 기준 날짜·시간 생성, 문자열 변환, 기간 계산을 공통 제공한다.
 *  - 업무 설명: yyyyMMdd 문자열 날짜, 조회 기간 제한, 만 나이, 레거시 java.util.Date 변환 등 SI 공통 날짜 처리.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 오늘·현재(Asia/Seoul)  2) STRICT 파싱·포맷  3) 기간·나이·월말·Date 변환
 * 코딩 순서 : ① 패턴 상수 → ② STRICT 포맷터 → ③ Optional 파싱 → ④ 계산 메서드
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
/**
 * 날짜·시간 유틸 (한국 표준시 기준). 문자열 파싱은 STRICT 모드로 20240230 같은 없는 날짜를 거부한다.
 * <pre>
 * todayString()                       → "20261111"
 * parseDate("20240229")               → Optional[2024-02-29]
 * formatDashed("20261111")            → "2026-11-11"
 * isValidPeriod(from, to, 366)        → 조회 기간 검증(시작 ≤ 종료, 최대 일수)
 * age(birth, today)                   → 만 나이
 * plusDays("20261130", 1)             → "20261201"
 * startOfDay(date) / startOfNextDay(date) → DATETIME 범위 조회 (created_at &gt;= 시작 AND created_at &lt; 다음날)
 * toLocalDateTime(date) / toDate(ldt) → 레거시 java.util.Date 변환
 * </pre>
 * 공휴일은 연도별 데이터가 필요하므로 여기서 다루지 않는다(공통코드·휴일 테이블 사용).
 */
public final class DateTimeUtils {

    public static final ZoneId ZONE_SEOUL = ZoneId.of("Asia/Seoul");

    public static final String PATTERN_DATE = "uuuuMMdd";
    public static final String PATTERN_DATE_DASH = "uuuu-MM-dd";
    public static final String PATTERN_DATETIME = "uuuuMMddHHmmss";
    public static final String PATTERN_DATETIME_DASH = "uuuu-MM-dd HH:mm:ss";
    public static final String PATTERN_YEAR_MONTH = "uuuuMM";
    public static final String PATTERN_YEAR_MONTH_DASH = "uuuu-MM";

    private static final DateTimeFormatter DATE = strict(PATTERN_DATE);
    private static final DateTimeFormatter DATE_DASH = strict(PATTERN_DATE_DASH);
    private static final DateTimeFormatter DATETIME = strict(PATTERN_DATETIME);
    private static final DateTimeFormatter DATETIME_DASH = strict(PATTERN_DATETIME_DASH);
    private static final DateTimeFormatter YEAR_MONTH = strict(PATTERN_YEAR_MONTH);
    private static final DateTimeFormatter YEAR_MONTH_DASH = strict(PATTERN_YEAR_MONTH_DASH);

    private DateTimeUtils() {
    }

    /** 오늘 (Asia/Seoul). 서버 기본 시간대와 무관하게 동일한 결과를 준다. */
    public static LocalDate today() {
        return LocalDate.now(ZONE_SEOUL);
    }

    /** 현재 일시 (Asia/Seoul). */
    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE_SEOUL);
    }

    /** 오늘 yyyyMMdd. */
    public static String todayString() {
        return today().format(DATE);
    }

    /** 현재 yyyyMMddHHmmss. */
    public static String nowString() {
        return now().format(DATETIME);
    }

    /** yyyyMMdd 또는 yyyy-MM-dd 문자열 → 날짜. 형식이 틀리거나 없는 날짜면 empty. */
    public static Optional<LocalDate> parseDate(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        return parse(trimmed, trimmed.indexOf('-') > 0 ? DATE_DASH : DATE, LocalDate::from);
    }

    /** yyyyMMddHHmmss 또는 yyyy-MM-dd HH:mm:ss 문자열 → 일시. 형식이 틀리면 empty. */
    public static Optional<LocalDateTime> parseDateTime(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        return parse(trimmed, trimmed.indexOf('-') > 0 ? DATETIME_DASH : DATETIME, LocalDateTime::from);
    }

    /** 날짜 문자열이 실제 존재하는 날짜인지 (yyyyMMdd / yyyy-MM-dd). */
    public static boolean isValidDate(String value) {
        return parseDate(value).isPresent();
    }

    /** 날짜 → 지정 패턴 문자열. null 이면 null. 패턴은 상수(PATTERN_*) 사용을 권장한다. */
    public static String format(LocalDate date, String pattern) {
        return date == null ? null : date.format(DateTimeFormatter.ofPattern(pattern));
    }

    /** 일시 → 지정 패턴 문자열. null 이면 null. */
    public static String format(LocalDateTime dateTime, String pattern) {
        return dateTime == null ? null : dateTime.format(DateTimeFormatter.ofPattern(pattern));
    }

    /** yyyyMMdd → yyyy-MM-dd. 형식이 틀리면 원본 그대로 반환. */
    public static String formatDashed(String yyyyMMdd) {
        return parseDate(yyyyMMdd).map(date -> date.format(DATE_DASH)).orElse(yyyyMMdd);
    }

    /** 두 날짜 사이 일수 (to - from). */
    public static long daysBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.DAYS.between(from, to);
    }

    /**
     * 조회 기간 검증: 둘 다 있고, 시작 ≤ 종료이며, 기간(양 끝 포함 일수)이 maxDays 이하.
     * 기간 제한이 없으면 maxDays 에 0 이하를 준다.
     */
    public static boolean isValidPeriod(LocalDate from, LocalDate to, long maxDays) {
        if (from == null || to == null || from.isAfter(to)) {
            return false;
        }
        return maxDays <= 0 || daysBetween(from, to) + 1 <= maxDays;
    }

    /** 토·일 여부. */
    public static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    /** 해당 월의 첫날. */
    public static LocalDate firstDayOfMonth(LocalDate date) {
        return date.with(TemporalAdjusters.firstDayOfMonth());
    }

    /** 해당 월의 말일. */
    public static LocalDate lastDayOfMonth(LocalDate date) {
        return date.with(TemporalAdjusters.lastDayOfMonth());
    }

    /** 한글 요일 한 글자 ("월" ~ "일"). */
    public static String dayOfWeekKorean(LocalDate date) {
        return date.getDayOfWeek().getDisplayName(TextStyle.NARROW, Locale.KOREAN);
    }

    /** 만 나이 (기준일 기준). 생일이 기준일보다 뒤면 IllegalArgumentException. */
    public static int age(LocalDate birthDate, LocalDate baseDate) {
        if (birthDate.isAfter(baseDate)) {
            throw new IllegalArgumentException("생년월일이 기준일보다 늦습니다.");
        }
        return Period.between(birthDate, baseDate).getYears();
    }

    /** yyyyMMdd(또는 yyyy-MM-dd) 에 일수를 더한 yyyyMMdd. 형식이 틀리면 IllegalArgumentException. */
    public static String plusDays(String date, long days) {
        return requireDate(date).plusDays(days).format(DATE);
    }

    /** yyyyMMdd(또는 yyyy-MM-dd) 에 개월 수를 더한 yyyyMMdd (말일 보정: 0131 + 1개월 → 0228/0229). */
    public static String plusMonths(String date, long months) {
        return requireDate(date).plusMonths(months).format(DATE);
    }

    /** 두 날짜 사이 개월 수 (만 개월). */
    public static long monthsBetween(LocalDate from, LocalDate to) {
        return ChronoUnit.MONTHS.between(from, to);
    }

    /** from ≤ date ≤ to (양 끝 포함). null 이 하나라도 있으면 false. */
    public static boolean isBetween(LocalDate date, LocalDate from, LocalDate to) {
        return date != null && from != null && to != null && !date.isBefore(from) && !date.isAfter(to);
    }

    /** yyyyMM 또는 yyyy-MM → 연월. 형식이 틀리면 empty. */
    public static Optional<YearMonth> parseYearMonth(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String trimmed = value.trim();
        return parse(trimmed, trimmed.indexOf('-') > 0 ? YEAR_MONTH_DASH : YEAR_MONTH, YearMonth::from);
    }

    /** 그날 00:00:00.000 (조회 시작). */
    public static LocalDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay();
    }

    /** 다음날 00:00:00.000 (조회 종료는 "&lt; 다음날" 로 비교해 밀리초 누락 방지). */
    public static LocalDateTime startOfNextDay(LocalDate date) {
        return date.plusDays(1).atStartOfDay();
    }

    /** java.util.Date → LocalDateTime (Asia/Seoul). null 이면 null. */
    public static LocalDateTime toLocalDateTime(Date date) {
        return date == null ? null : LocalDateTime.ofInstant(date.toInstant(), ZONE_SEOUL);
    }

    /** java.util.Date → LocalDate (Asia/Seoul). null 이면 null. */
    public static LocalDate toLocalDate(Date date) {
        return date == null ? null : toLocalDateTime(date).toLocalDate();
    }

    /** LocalDateTime(Asia/Seoul) → java.util.Date. null 이면 null. */
    public static Date toDate(LocalDateTime dateTime) {
        return dateTime == null ? null : Date.from(dateTime.atZone(ZONE_SEOUL).toInstant());
    }

    /** LocalDate → 그날 00:00 의 java.util.Date. null 이면 null. */
    public static Date toDate(LocalDate date) {
        return date == null ? null : toDate(date.atStartOfDay());
    }

    private static LocalDate requireDate(String value) {
        return parseDate(value).orElseThrow(() -> new IllegalArgumentException("날짜 형식이 올바르지 않습니다."));
    }

    private static DateTimeFormatter strict(String pattern) {
        return DateTimeFormatter.ofPattern(pattern).withResolverStyle(ResolverStyle.STRICT);
    }

    private static <T> Optional<T> parse(String value, DateTimeFormatter formatter, TemporalQuery<T> query) {
        try {
            return Optional.of(formatter.parse(value, query));
        } catch (DateTimeException e) {
            // 형식 오류는 호출부가 empty 로 판단한다 (입력값은 로그에 남기지 않음)
            return Optional.empty();
        }
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 1) 오늘·현재(Asia/Seoul)  2) STRICT 파싱·포맷  3) 기간·나이·월말·Date 변환
 * - 데이터 흐름 : 문자열 → (STRICT 파싱) → LocalDate/LocalDateTime → 계산 → 포맷 문자열.
 * - 개선 포인트 : 공휴일·영업일 계산은 휴일 테이블 기반으로 별도 구현이 필요하다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) ResolverStyle.STRICT : 기본(SMART)은 2월 30일을 말일로 보정한다. STRICT 는 없는 날짜를 오류로 처리한다. 연도는 uuuu 패턴을 써야 한다.
 * 2) 시간대(ZoneId) : 서버 기본 시간대가 UTC 이면 now() 결과가 9시간 다르다. Asia/Seoul 을 명시해 서버 설정과 무관하게 만든다.
 * ============================================================================
 */
