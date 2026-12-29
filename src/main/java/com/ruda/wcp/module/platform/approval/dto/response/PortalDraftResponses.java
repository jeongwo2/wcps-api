package com.ruda.wcp.module.platform.approval.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

public final class PortalDraftResponses {
    private PortalDraftResponses() { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Save(Long id, Long version, String statusCode, LocalDateTime autosavedAt, String docNo) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Page(List<ApprovalResponse> list, long total, int page, int size, int totalPages) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Form(Long formId, String formCode, String formNm, String formCatCode,
            String bizTypeCode, Integer keepYears, String tplHtml, String delegateRole) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Forms(List<Form> quick, List<Form> favorites, List<Form> recent, List<Form> list) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record LineSuggestion(List<Long> lines, List<Long> cc, String ruleMsg, List<String> warnings) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Action(String statusCode, Long version) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Deleted(Long id) { }
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(long myIng, long myDone, long myReturned, long cc, Long ccUnread,
            LocalDateTime asOf) { }
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record WaitSummary(long total, long urgent, String coverage) { }
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Copy(Long docId, List<String> warnings) { }
}
