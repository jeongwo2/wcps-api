package com.ruda.wcp.module.operation.integration.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.databind.JsonNode;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.util.DateTimeUtils;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/** OAM_IF_MGT 계약. 전문은 응답 생성 시 마스킹하며 원본 재전송 입력을 받지 않는다. */
public final class InterfaceDtos {
    private InterfaceDtos() {}
    @Getter @Setter
    public static class Search extends PageCondition {
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate fromDate = DateTimeUtils.today();
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) private LocalDate toDate = DateTimeUtils.today();
        @Pattern(regexp = "^$|HR|GW|ATT|ERP|SSO") private String systemCode = "";
        @Size(max = 64) @Pattern(regexp = "[A-Z0-9_]*") private String jobCode = "";
        @Pattern(regexp = "ALL|FAILED|SUCCESS") private String state = "FAILED";
        @Size(max = 100) private String keyword = "";
        public LocalDateTime getFrom() { return fromDate.atStartOfDay(); }
        public LocalDateTime getTo() { return toDate.plusDays(1).atStartOfDay(); }
    }
    public record Source(String code, String name, String mode, String lastStatus, LocalDateTime lastAt,
            long failures, int retryLimit, boolean enabled, boolean ready) {}
    public record Run(long id, String systemCode, String systemName, String jobCode, String jobName,
            String direction, String transactionId, LocalDateTime createdAt, String status,
            long totalCount, long successCount, long failedCount, long pendingCount, int attempts, int retryLimit) {}
    public record RecordItem(long id, String businessKey, String status, int attempts, boolean retryable) {}
    public record Attempt(String type, String status, LocalDateTime createdAt, String actor) {}
    public record Detail(Run run, String requestUrl, String errorCode, String errorSummary, String traceId,
            JsonNode requestPayload, JsonNode responsePayload, List<RecordItem> records, List<Attempt> attempts,
            boolean ready, boolean truncated) {}
    public record Retry(@NotBlank @Pattern(regexp = "[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}") String requestId,
            @Size(max = 100) List<@NotNull @Positive Long> runIds,
            @Size(max = 100) List<@NotNull @Positive Long> recordIds) {
        @AssertTrue public boolean isSelectionValid() {
            return (runIds != null && !runIds.isEmpty()) != (recordIds != null && !recordIds.isEmpty());
        }
    }
    public record Trigger(@NotBlank @Pattern(regexp = "[a-fA-F0-9]{8}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{4}-[a-fA-F0-9]{12}") String requestId) {}
    public record Receipt(String requestId, int accepted, String status) {}
    public record Connection(String status, String message) {}
}
