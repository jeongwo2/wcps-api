package com.ruda.wcp.module.content.participation.dto;

import java.util.List;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class EventDtos {
    private EventDtos() { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ApplyRequest(Map<String, Object> option, @Size(max = 200) String memo,
            @Pattern(regexp = "Y|N") String addCalendarYn) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EditRequest(Map<String, Object> option, @Size(max = 200) String memo,
            @Pattern(regexp = "Y|N") String addCalendarYn, Integer version) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EventRow(Long eventId, String eventTypeCode, String title, String place, String startsAt,
            String endsAt, String applyFrom, String applyTo, Integer maxCnt, int appliedCnt, Integer remainCnt,
            int waitingCnt, String waitlistYn, String eventState, String myStatus, Integer waitlistNo,
            String eligibleYn) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PageData(List<EventRow> list, long total, int page, int size, int totalPages) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(long openCnt, long mineCnt, long closedCnt, long myAppliedCnt,
            long myWaitingCnt, EventRow nextEvent) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Capacity(Integer maxCnt, int appliedCnt, Integer remainCnt, String waitlistYn,
            Integer waitlistMax, int waitingCnt, String asOf) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MyApplication(Long applicationId, String status, Integer waitlistNo, Map<String, Object> option,
            String memo, String appliedAt, String cancelableYn, int version, String calendarYn) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record FileRow(Long fileId, String fileNm, long fileSize, String scanStatus) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(@JsonUnwrapped EventRow event, String description, String cancelTo, String ownerDeptNm,
            String managerContact, int feeAmt, String workCreditYn, String scopeText,
            long applyOpenInSec, Capacity capacity, List<Map<String, Object>> applyForm,
            List<FileRow> files, MyApplication myApplication) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ApplyResult(Long applicationId, String status, Integer waitlistNo, int appliedCnt,
            Integer maxCnt, String appliedAt, String calendarYn) { }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EditResult(int version, String updatedAt, String calendarYn) { }
}
