package com.ruda.wcp.module.operation.batch.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminRequests.ParamDef;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.dto.BatchAdminResponses
 * 프로그램 목적: 배치스케줄 관리(OAM_BATCH_MGT) 응답 DTO 묶음(snake_case). 일시는 KST(DB 와 같은 기준)다.
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class BatchAdminResponses {

    private BatchAdminResponses() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record JobRow(Long batchJobId, String jobCode, String jobNm, String bizGroupCode, String cronExpr, String cronDesc,
            LocalDateTime nextFireAt, String useYn, String manualRunYn, String registeredYn, String lastStatusCode,
            LocalDateTime lastStartedAt, boolean canRun) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record JobCounts(long active, long inactive, long lastFailed, long running) {
    }

    /** 작업 목록 + 칩 건수(검색 조건과 무관한 전체 기준) */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record JobList(List<JobRow> list, long total, JobCounts counts) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record JobDetail(Long batchJobId, String jobCode, String jobNm, String bizGroupCode, String cronExpr, String cronDesc,
            String useYn, String manualRunYn, String registeredYn, String description, List<ParamDef> paramSchema,
            String updatedBy, LocalDateTime updatedAt, int version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SaveResult(Long batchJobId, int version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CronPreview(boolean valid, String cronDesc, List<LocalDateTime> nextFireTimes, long minIntervalMin) {
    }

    /** 등록 가능 작업(서버에 실행 프로그램이 있는 것) */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RegistryRow(String jobName, String registeredYn) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RunRow(Long batchRunId, String triggerTypeCode, String jobParams, LocalDateTime startedAt, LocalDateTime endedAt,
            long durationSec, String statusCode, Integer readCnt, Integer writeCnt, Integer skipCnt, String requestedBy,
            Long retryOfRunId, boolean canRestart) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RunList(List<RunRow> list, long total, long runningCnt) {
    }

    /** 실행 상세. steps 는 Step 단위 기록이 없어 항상 빈 목록이다(설계서 4.1 확인필요). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RunDetail(RunRow run, String jobCode, Map<String, String> params, List<Object> steps, String errorMsg, String reason,
            String traceId) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RunAccepted(Long batchRunId, String jobCode, String triggerTypeCode, String statusCode, LocalDateTime startedAt,
            Long retryOfRunId) {
    }
}
