package com.ruda.wcp.module.operation.batch.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.dto.BatchAdminRequests
 * 프로그램 목적: 배치스케줄 관리(OAM_BATCH_MGT) 요청 DTO 묶음. JSON 은 snake_case, 쿼리 DTO 는 setter 별칭으로 snake_case 를 받는다.
 *  - 낙관적 잠금 version 은 tb_batch_job.version(수정 시 1 증가)이다.
 * 변경이력: 2026.12.15  WCPS    최초작성 (설계서 SDS-OAM_BATCH_MGT v0.1)
 * ============================================================================
 */
public final class BatchAdminRequests {

    public static final int REASON_MIN = 10;
    public static final int REASON_MAX = 500;
    public static final int MAX_PERIOD_DAYS = 90;
    private BatchAdminRequests() {
    }

    /** 작업 목록 검색 조건. 직전결과(lastStatus)는 작업별 최신 실행 1건의 상태다. */
    @Getter
    @Setter
    public static class JobSearch extends PageCondition {
        @Size(max = 30)
        @Pattern(regexp = "^[A-Z0-9_]*$")
        private String bizGroup;
        @Pattern(regexp = "^(ALL|Y|N)$")
        private String useYn = "ALL";
        @Pattern(regexp = "^(ALL|FAILED|RUNNING)$")
        private String lastStatus = "ALL";
        @Size(min = 2, max = 100)
        private String keyword;

        public void setBiz_group(String v) {
            this.bizGroup = v;
        }

        public void setUse_yn(String v) {
            this.useYn = v;
        }

        public void setLast_status(String v) {
            this.lastStatus = v;
        }
    }

    /** 실행 이력 검색 조건. 기간 기본은 최근 30일, 최대 90일(서비스에서 검증). */
    @Getter
    @Setter
    public static class RunSearch extends PageCondition {
        private LocalDate from;
        private LocalDate to;
        @Pattern(regexp = "^(SUCCESS|FAILED|RUNNING|RETRY_REQUESTED)$")
        private String status;
        @Pattern(regexp = "^(SCHEDULE|MANUAL|RERUN)$")
        private String triggerType;

        public void setTrigger_type(String v) {
            this.triggerType = v;
        }
    }

    /** 허용 파라미터 1개 정의. type 은 DATE8, INT, STR, ENUM(A|B). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ParamDef(
            @NotBlank @Size(max = 40) @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]*$") String name,
            @NotBlank @Size(max = 60) @Pattern(regexp = "^(DATE8|INT|STR|ENUM\\([A-Z0-9_|]+\\))$") String type,
            boolean required) {
    }

    /** 작업 등록(jobName 필수)·수정(version 필수) 본문. 수정 시 jobName 은 무시한다(업무 키 변경 불가). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record JobSave(
            @Size(max = 50) @Pattern(regexp = "^[A-Z0-9_]*$") String jobName,
            @NotBlank @Size(min = 2, max = 150) String jobNm,
            @NotBlank @Size(max = 30) @Pattern(regexp = "^[A-Z0-9_]+$") String bizGroupCode,
            @Size(max = 50) String cronExpr,
            @NotNull @YesNo String useYn,
            @NotNull @YesNo String manualRunYn,
            @Size(max = 10) List<@Valid ParamDef> paramSchema,
            @Size(max = 200) String description,
            @NotBlank @Size(min = REASON_MIN, max = REASON_MAX) String reason,
            @PositiveOrZero Integer version) {
    }

    /** 수동 실행 본문. 키·값 형식은 서비스가 작업별 정의로 다시 검증한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RunRequest(
            @NotNull @Size(max = 10) Map<@Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]{0,39}$") String, @Size(max = 200) String> jobParams,
            @NotBlank @Size(min = REASON_MIN, max = REASON_MAX) String reason) {
    }

    /** 재실행 본문(사유만) */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReasonRequest(@NotBlank @Size(min = REASON_MIN, max = REASON_MAX) String reason) {
    }
}
