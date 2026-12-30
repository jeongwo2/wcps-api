package com.ruda.wcp.module.devportal.log.service;

import com.ruda.wcp.module.devportal.log.dto.DevLogQuery;
import com.ruda.wcp.module.devportal.log.mapper.DevLogMapper;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.devportal.support.service.DevEnvironment;
import com.ruda.wcp.module.devportal.support.dto.DevPage;
import com.ruda.wcp.module.devportal.support.service.DeveloperChecker;

import lombok.RequiredArgsConstructor;

/** 감사와 연계 실행 이력을 공통 Trace ID로 연결한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DevLogService {
    private static final int MAX_TRACE_EVENTS = 100;
    private final DevLogMapper mapper;
    private final DevEnvironment environment;
    private final DeveloperChecker checker;

    public DevPage<Row> page(DevLogQuery query) {
        String env = prepare(query);
        long count = mapper.summary(query).stream().mapToLong(row -> row.getLong("eventCount")).sum();
        return new DevPage<>(count <= query.getOffset() ? List.of()
                : mapper.page(query).stream().map(row -> toRow(row, env)).toList(), count);
    }

    public Summary summary(DevLogQuery query) {
        prepare(query);
        Map<String, Long> kinds = new TreeMap<>();
        Map<String, Long> results = new TreeMap<>();
        long total = 0;
        for (CamelHashMap row : mapper.summary(query)) {
            long count = row.getLong("eventCount");
            kinds.merge(row.getString("kind"), count, Long::sum);
            results.merge(row.getString("resultCode"), count, Long::sum);
            total += count;
        }
        return new Summary(total, kinds, results);
    }

    public Trace trace(String traceId, String requestedEnv) {
        String env = requireAccess(requestedEnv);
        var rows = mapper.trace(traceId, DateTimeUtils.now().minusDays(7));
        if (rows.isEmpty()) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        Instant first = time(rows.get(0));
        Integer firstFail = null;
        var events = new ArrayList<Event>();
        for (CamelHashMap data : rows.stream().limit(MAX_TRACE_EVENTS).toList()) {
            Row row = toRow(data, env);
            int seq = events.size() + 1;
            if ("FAIL".equals(row.resultCode()) && firstFail == null) {
                firstFail = seq;
            }
            events.add(new Event(seq, Duration.between(first, row.occurredAt()).toMillis(), row.occurredAt(),
                    row.kind(), row.sourceId(), row.target(), row.resultCode()));
        }
        return new Trace(traceId, env, firstFail, rows.size() > MAX_TRACE_EVENTS, events);
    }

    public Detail detail(DevLogQuery.Kind kind, long id, String requestedEnv) {
        String env = requireAccess(requestedEnv);
        CamelHashMap row = mapper.detail(kind.name(), id);
        if (row == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return new Detail(toRow(row, env), new Metadata(row.getString("errorCode"), row.getInteger("httpStatus")));
    }

    private String prepare(DevLogQuery query) {
        String env = requireAccess(query.getEnv());
        OffsetDateTime end = query.getTo() == null ? OffsetDateTime.now(DateTimeUtils.ZONE_SEOUL) : query.getTo();
        OffsetDateTime start = query.getFrom() == null ? end.minusHours(1) : query.getFrom();
        if (!start.isBefore(end) || Duration.between(start, end).compareTo(Duration.ofDays(7)) > 0) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        query.setTo(end);
        query.setFrom(start);
        return env;
    }

    private String requireAccess(String requestedEnv) {
        checker.requireDeveloper("DVP_DEV_LOG");
        return environment.requireCurrent(requestedEnv);
    }

    private Row toRow(CamelHashMap row, String env) {
        return new Row(row.getString("kind"), row.getLong("sourceId"), env, time(row), row.getString("traceId"),
                row.getString("target"), row.getString("ifCode"), row.getString("resultCode"), row.getString("srcStatus"),
                row.getLong("elapsedMs"));
    }

    private Instant time(CamelHashMap row) {
        return row.getLocalDateTime("occurredAt").atZone(DateTimeUtils.ZONE_SEOUL).toInstant();
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Row(String kind, long sourceId, String env, Instant occurredAt, String traceId, String target,
            String ifCode, String resultCode, String srcStatus, Long elapsedMs) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(long total, Map<String, Long> byKind, Map<String, Long> byResult) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Event(int seq, long offsetMs, Instant occurredAt, String kind, long sourceId, String target, String resultCode) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Trace(String traceId, String env, Integer firstFailSeq, boolean truncated, List<Event> events) {
    }

    public record Detail(Row row, Metadata detail) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Metadata(String errorCode, Integer httpStatus) {
    }
}
