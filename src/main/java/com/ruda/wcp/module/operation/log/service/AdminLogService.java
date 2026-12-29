package com.ruda.wcp.module.operation.log.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.operation.log.dto.request.AdminLogSearch;
import com.ruda.wcp.module.operation.log.mapper.AdminLogMapper;
import com.ruda.wcp.module.operation.log.mapper.AdminLogMapper.Filter;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminLogService {

    public enum Kind { LOGIN, PII, DENY, ERROR, AUDIT, REFERENCE }

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private static final int EXPORT_LIMIT = 10_000;
    private final AdministratorChecker administratorChecker;
    private final AdminLogMapper mapper;
    private final LogRecorder logRecorder;

    public PageResponse<CamelHashMap> search(Kind kind, AdminLogSearch query) {
        administratorChecker.requireAdministrator();
        Filter filter = filter(kind, query, query.getSize(), query.getOffset());
        return PageResponse.ofLoaded(mapper.count(filter), query, () -> masked(mapper.list(filter)));
    }

    public List<CamelHashMap> summary(Kind kind, AdminLogSearch query) {
        administratorChecker.requireAdministrator();
        return mapper.summary(filter(kind, query, 0, 0));
    }

    public List<LoginFailure> loginFailures(AdminLogSearch query, boolean byIp) {
        administratorChecker.requireAdministrator();
        return mapper.loginFailures(filter(Kind.LOGIN, query, query.getSize(), query.getOffset()), byIp).stream()
                .map(row -> new LoginFailure(byIp ? MaskingUtils.maskIp(row.getString("target"))
                        : MaskingUtils.maskName(row.getString("target")), row.getLong("failureCount", 0L),
                        row.getLocalDateTime("lastFailedAt"))).toList();
    }

    public record LoginFailure(String target, long failureCount, LocalDateTime lastFailedAt) {}

    public List<String> targets() {
        administratorChecker.requireAdministrator();
        return mapper.targets();
    }

    public CamelHashMap detail(Kind kind, long id) {
        administratorChecker.requireAdministrator();
        return mask(requireRow(kind, id));
    }

    public List<CamelHashMap> trace(String traceId) {
        administratorChecker.requireAdministrator();
        return masked(mapper.trace(traceId));
    }

    public List<CamelHashMap> actions(long id) {
        administratorChecker.requireAdministrator();
        requireRow(Kind.ERROR, id);
        return masked(mapper.actions(id));
    }

    @Transactional
    public ExportFile export(Kind kind, AdminLogSearch query, String reason, String ip) {
        String actor = administratorChecker.requireAdministrator();
        reason = reason.strip();
        if (reason.length() < 10) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<CamelHashMap> rows = mapper.list(filter(kind, query, EXPORT_LIMIT + 1, 0));
        if (rows.size() > EXPORT_LIMIT) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        String name = kind.name().toLowerCase(Locale.ROOT);
        ExportFile file = ExcelUtils.toExportFile(name + "-logs.xlsx", "이력", List.of(
                new ExcelColumn<>("이력 ID", row -> row.getString("id")),
                new ExcelColumn<>("발생 일시", row -> row.getString("occurredAt")),
                new ExcelColumn<>("수행자", row -> row.getString("actor")),
                new ExcelColumn<>("유형", row -> row.getString("eventType")),
                new ExcelColumn<>("상태", row -> row.getString("status")),
                new ExcelColumn<>("추적 ID", row -> row.getString("traceId"))), masked(rows));
        logRecorder.recordPersonalDataAccess(actor, "OAM_LOG_" + kind.name(), LogRecorder.TARGET_LIST,
                "EXPORT", reason, ip);
        return file;
    }

    private CamelHashMap requireRow(Kind kind, long id) {
        CamelHashMap row = mapper.detail(kind.name(), id);
        if (row == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return row;
    }

    private static List<CamelHashMap> masked(List<CamelHashMap> rows) {
        return rows.stream().map(AdminLogService::mask).toList();
    }

    private static CamelHashMap mask(CamelHashMap row) {
        row.computeIfPresent("actor", (key, value) -> MaskingUtils.maskName(value.toString()));
        row.computeIfPresent("clientIp", (key, value) -> MaskingUtils.maskIp(value.toString()));
        row.computeIfPresent("resourceKey", (key, value) -> MaskingUtils.maskName(value.toString()));
        return row;
    }

    private static Filter filter(Kind kind, AdminLogSearch query, int limit, long offset) {
        LocalDate today = DateTimeUtils.today();
        try {
            LocalDateTime from = query.getFrom() == null ? today.minusDays(6).atStartOfDay()
                    : parse(query.getFrom(), false);
            LocalDateTime to = query.getTo() == null ? today.plusDays(1).atStartOfDay()
                    : parse(query.getTo(), true);
            if (!from.isBefore(to) || to.isAfter(from.plusDays(93))) {
                throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            }
            return new Filter(kind.name(), query, from, to, limit, offset);
        } catch (DateTimeParseException ex) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    private static LocalDateTime parse(String value, boolean end) {
        if (value.length() == 10) {
            return LocalDate.parse(value).plusDays(end ? 1 : 0).atStartOfDay();
        }
        return OffsetDateTime.parse(value).atZoneSameInstant(SEOUL).toLocalDateTime();
    }
}
