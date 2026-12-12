package com.ruda.wcp.module.operation.log.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import jakarta.validation.constraints.*;

/** 운영 스냅샷과 오류 조치 DTO. 미측정 지표는 null이며 0으로 대신하지 않는다. */
public record OpsStatusResponse(LocalDateTime generatedAt, List<ServiceState> services, Kpi kpi,
        List<Hour> hourly, List<ErrorLogResponse> recentErrors, List<Channel> channels, List<Batch> batches) {
    public record ServiceState(String name, String status, String description) {}
    public record Kpi(Long concurrentUsers, long loginCount, long loginSuccess, long errors, long openErrors, long notificationFailures) {}
    public record Hour(int hour, long visitors, long errors) {}
    public record Channel(String channel, long total, long success, long failed, long pending) {}
    public record Batch(String name, String status, LocalDateTime lastRunAt) {}
    public record Detail(Long id, String traceId, LocalDateTime occurredAt, String systemName,
            String httpMethod, String uri, String userIp, String actor, Integer httpStatus,
            String errorCode, String summary, String stackSummary, String status, String memo,
            long version, boolean retryAllowed, String retryReason) {}
    public record Action(@NotBlank @Pattern(regexp = "OPEN|IN_PROGRESS|CLOSED|IGNORED") String status,
            @NotNull @Size(max = 1000) String memo, @NotNull @PositiveOrZero Long version) {}
}
