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

/** 인증 로그에 저장된 본인의 로그인 성공·실패 이력. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyLoginHistoryService {
    private final MyLoginHistoryMapper mapper;
    private final UserIdResolver userIdResolver;

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Row(Long histId, LocalDateTime occurredAt, String eventCode, String result, String ipMasked) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(long total, long success, long fail) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record History(List<Row> list, long total, Summary summary, String coverage) { }

    public History list(LocalDate from, LocalDate to, String result, String zone, String deviceType,
            int page, int size, String sort) {
        LocalDate today = DateTimeUtils.today();
        LocalDate first = from == null ? today.minusDays(29) : from;
        LocalDate last = to == null ? today : to;
        if (first.isBefore(today.minusYears(1)) || last.isAfter(today) || first.isAfter(last)
                || ChronoUnit.DAYS.between(first, last) >= 90
                || page < 1 || page > PageCondition.MAX_PAGE || size < 1 || size > PageCondition.MAX_SIZE
                || !(result == null || result.isBlank() || "ALL".equals(result)
                        || "SUCCESS".equals(result) || "FAIL".equals(result))
                || !(zone == null || "ALL".equals(zone))
                || !(deviceType == null || "ALL".equals(deviceType))
                || !"occurred_at,desc".equals(sort)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        String resultCode = result == null || result.isBlank() || "ALL".equals(result) ? null : result;
        Long userId = userIdResolver.requireUserId();
        LocalDateTime fromAt = first.atStartOfDay();
        LocalDateTime toExclusive = last.plusDays(1).atStartOfDay();
        long summaryTotal = 0;
        long success = 0;
        long fail = 0;
        for (CamelHashMap count : mapper.selectCounts(userId, fromAt, toExclusive)) {
            summaryTotal += count.getLong("cnt", 0L);
            if ("SUCCESS".equals(count.getString("resultCode"))) success = count.getLong("cnt", 0L);
            if ("FAIL".equals(count.getString("resultCode"))) fail = count.getLong("cnt", 0L);
        }
        long total = mapper.countRows(userId, fromAt, toExclusive, resultCode);
        List<Row> list = total == 0 ? List.of() : mapper.selectRows(userId, fromAt, toExclusive, resultCode,
                size, (long) (page - 1) * size).stream().map(this::toRow).toList();
        return new History(list, total, new Summary(summaryTotal, success, fail), "LOGIN_LOG_ONLY");
    }

    private Row toRow(CamelHashMap row) {
        return new Row(row.getLong("histId"), row.getLocalDateTime("occurredAt"), row.getString("eventCode"),
                row.getString("result"), MaskingUtils.maskIp(row.getString("connectIp")));
    }
}
