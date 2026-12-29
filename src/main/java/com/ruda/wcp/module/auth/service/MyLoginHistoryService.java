package com.ruda.wcp.module.auth.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.auth.mapper.MyLoginHistoryMapper;
import com.ruda.wcp.global.security.UserIdResolver;

import lombok.RequiredArgsConstructor;

/**
 * 인증 로그에 저장된 본인의 로그인 성공·실패 이력.
 * [변경 2026.12.29] 조건 검증·건수 요약을 메서드로 분리 — 동작 변경 없음
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyLoginHistoryService {
    private static final int DEFAULT_DAYS = 30; // 기간을 생략하면 오늘 포함 최근 30일
    private static final int MAX_DAYS = 90;
    private static final String ALL = "ALL";
    private static final String SUCCESS = "SUCCESS";
    private static final String FAIL = "FAIL";

    private final MyLoginHistoryMapper mapper;
    private final UserIdResolver userIdResolver;

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Row(Long histId, LocalDateTime occurredAt, String eventCode, String result, String ipMasked) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(long total, long success, long fail) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record History(List<Row> list, long total, Summary summary, String coverage) { }

    /**
     * 본인 로그인 이력. 요약(summary)은 결과 필터와 관계없이 기간 전체를 세고, 목록만 결과로 거른다.
     * @param from 시작일(생략하면 최근 30일), to 종료일(생략하면 오늘). 1년 이내에서 최대 90일
     */
    public History list(LocalDate from, LocalDate to, String result, String zone, String deviceType,
            int page, int size, String sort) {
        LocalDate today = DateTimeUtils.today();
        LocalDate first = from == null ? today.minusDays(DEFAULT_DAYS - 1L) : from;
        LocalDate last = to == null ? today : to;
        requireValidPeriod(first, last, today);
        requireValidPaging(page, size, sort);
        requireSupportedFilter(result, zone, deviceType);
        String resultCode = result == null || result.isBlank() || ALL.equals(result) ? null : result; // null 이면 전체

        Long userId = userIdResolver.requireUserId();
        LocalDateTime fromAt = first.atStartOfDay();
        LocalDateTime toExclusive = last.plusDays(1).atStartOfDay(); // 종료일 하루 전체를 포함한다
        Summary summary = summarize(userId, fromAt, toExclusive);
        long total = mapper.countRows(userId, fromAt, toExclusive, resultCode);
        List<Row> list = total == 0 ? List.of() : mapper.selectRows(userId, fromAt, toExclusive, resultCode,
                size, (long) (page - 1) * size).stream().map(this::toRow).toList();
        return new History(list, total, summary, "LOGIN_LOG_ONLY");
    }

    private static void requireValidPeriod(LocalDate first, LocalDate last, LocalDate today) {
        boolean outOfRange = first.isBefore(today.minusYears(1)) || last.isAfter(today);
        if (outOfRange || first.isAfter(last) || ChronoUnit.DAYS.between(first, last) >= MAX_DAYS) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** 정렬은 최신순 하나만 지원한다. */
    private static void requireValidPaging(int page, int size, String sort) {
        boolean badPage = page < 1 || page > PageCondition.MAX_PAGE;
        boolean badSize = size < 1 || size > PageCondition.MAX_SIZE;
        if (badPage || badSize || !"occurred_at,desc".equals(sort)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** 지역·기기 구분은 로그에 저장하지 않으므로 '전체'만 받는다. */
    private static void requireSupportedFilter(String result, String zone, String deviceType) {
        boolean validResult = result == null || result.isBlank() || ALL.equals(result)
                || SUCCESS.equals(result) || FAIL.equals(result);
        boolean validZone = zone == null || ALL.equals(zone);
        boolean validDevice = deviceType == null || ALL.equals(deviceType);
        if (!validResult || !validZone || !validDevice) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** DB 는 결과별 건수만 돌려주므로 전체·성공·실패로 합친다. */
    private Summary summarize(Long userId, LocalDateTime fromAt, LocalDateTime toExclusive) {
        long total = 0;
        long success = 0;
        long fail = 0;
        for (CamelHashMap row : mapper.selectCounts(userId, fromAt, toExclusive)) {
            long count = row.getLong("cnt", 0L);
            total += count;
            if (SUCCESS.equals(row.getString("resultCode"))) success = count;
            if (FAIL.equals(row.getString("resultCode"))) fail = count;
        }
        return new Summary(total, success, fail);
    }

    private Row toRow(CamelHashMap row) {
        return new Row(row.getLong("histId"), row.getLocalDateTime("occurredAt"), row.getString("eventCode"),
                row.getString("result"), MaskingUtils.maskIp(row.getString("connectIp")));
    }
}
