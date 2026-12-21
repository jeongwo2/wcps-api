package com.ruda.wcp.module.access.usergroup.dto.admin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 사용자 그룹 관리(UAM_USER_GRP) 요청 DTO 모음. JSON·쿼리 파라미터는 설계서대로 snake_case 이다.
 */
public final class GroupAdminRequests {

    private static final String TYPE = "ORG|MAN";
    private static final String SCOPE = "ALL|DIV|DEPT|SELF";

    private GroupAdminRequests() {
    }

    /** 목록 조회 조건 (GET). 쿼리 파라미터는 snake_case 별칭 setter 로 받는다. */
    @Getter
    @Setter
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class Search extends PageCondition {
        @Size(max = 50)
        private String keyword;
        @Pattern(regexp = "^[A-Z0-9_]{1,30}$")
        private String bizDivCode;
        @Pattern(regexp = TYPE)
        private String grpTypeCode;
        @YesNo
        private String useYn;
        @Positive
        private Long authorGrpId;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate baseDate;

        public LocalDate getEffectiveBaseDate() {
            return baseDate != null ? baseDate : DateTimeUtils.today();
        }

        public String getKeywordTrimmed() {
            return keyword == null || keyword.isBlank() ? null : keyword.trim();
        }

        @JsonIgnore
        public void setBiz_div_code(String value) {
            this.bizDivCode = value;
        }

        @JsonIgnore
        public void setGrp_type_code(String value) {
            this.grpTypeCode = value;
        }

        @JsonIgnore
        public void setUse_yn(String value) {
            this.useYn = value;
        }

        @JsonIgnore
        public void setAuthor_grp_id(Long value) {
            this.authorGrpId = value;
        }

        @JsonIgnore
        public void setBase_date(LocalDate value) {
            this.baseDate = value;
        }
    }

    /** 엑셀 다운로드 본문: 목록 조회 조건 + 사유(필수) */
    @Getter
    @Setter
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public static class Export extends Search {
        @NotBlank
        @Size(max = 200)
        private String reason;
    }

    /** 구성원 목록 조회 조건 */
    @Getter
    @Setter
    public static class MemberSearch extends PageCondition {
        @Size(max = 50)
        private String keyword;
        private boolean includeEnded;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate baseDate;

        public LocalDate getEffectiveBaseDate() {
            return baseDate != null ? baseDate : DateTimeUtils.today();
        }

        public String getKeywordTrimmed() {
            return keyword == null || keyword.isBlank() ? null : keyword.trim();
        }

        public void setInclude_ended(boolean value) {
            this.includeEnded = value;
        }

        public void setBase_date(LocalDate value) {
            this.baseDate = value;
        }
    }

    /** 변경 이력 조회 조건 */
    @Getter
    @Setter
    public static class HistorySearch extends PageCondition {
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate from;
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate to;
        @Size(max = 20)
        private String actionCode;

        public LocalDate getToNext() {
            return to == null ? null : to.plusDays(1);
        }

        public void setAction_code(String value) {
            this.actionCode = value;
        }
    }

    /** 유효권한 조회 조건 */
    @Getter
    @Setter
    public static class EffectiveSearch {
        @Positive
        private Long sysId;
        @Size(max = 50)
        private String keyword;
        private boolean grantedOnly;

        public String getKeywordTrimmed() {
            return keyword == null || keyword.isBlank() ? null : keyword.trim();
        }

        public void setSys_id(Long value) {
            this.sysId = value;
        }

        public void setGranted_only(boolean value) {
            this.grantedOnly = value;
        }
    }

    // ------------------------------------------------------------------ 저장 본문

    /** 인사연동 편입규칙 (sync_rule_json 에 저장) */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SyncRule(
            @Size(max = 20) List<@Positive Long> deptIds,
            boolean includeSub,
            @Size(max = 30) List<@Size(max = 20) String> dutyCodes,
            @Size(max = 30) List<@Size(max = 20) String> positionCodes,
            boolean includeConcurrent) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RoleLink(@NotNull @Positive Long authorGrpId, @Pattern(regexp = SCOPE) String dataScopeCode) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RoleRemove(@NotNull @Positive Long authorGrpId) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RoleChanges(@Size(max = 100) List<@Valid RoleLink> add, @Size(max = 100) List<@Valid RoleLink> update,
            @Size(max = 100) List<@Valid RoleRemove> remove) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MemberAdd(@NotNull @Positive Long userId, @NotNull LocalDate validFrom, LocalDate validTo,
            @Size(max = 200) String joinReason) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MemberUpdate(@NotNull @Positive Long userGroupMemberId, @NotNull LocalDate validFrom, LocalDate validTo) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MemberExclude(@NotNull @Positive Long userGroupMemberId, LocalDate excludeDate) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MemberChanges(@Size(max = 500) List<@Valid MemberAdd> add, @Size(max = 500) List<@Valid MemberUpdate> update,
            @Size(max = 500) List<@Valid MemberExclude> exclude) {
    }

    /** 등록·수정 공통 본문 (등록은 grp_code 필수·version 무시, 수정은 grp_code 무시·version 필수). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Save(
            @Pattern(regexp = "^GRP_[A-Z0-9_]{1,46}$") String grpCode,
            @NotBlank @Size(max = 100) String grpNm,
            @Pattern(regexp = "^[A-Z0-9_]{1,30}$") String bizDivCode,
            @NotBlank @Pattern(regexp = TYPE) String grpTypeCode,
            LocalDate validFrom,
            LocalDate validTo,
            @YesNo String useYn,
            @Size(max = 200) String description,
            @Valid SyncRule syncRule,
            @Valid RoleChanges roleChanges,
            @Valid MemberChanges memberChanges,
            Integer version,
            @NotBlank @Size(max = 200) String changeReason) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Copy(@NotBlank @Pattern(regexp = "^GRP_[A-Z0-9_]{1,46}$") String grpCode,
            @NotBlank @Size(max = 100) String grpNm, @YesNo String copyMembers) {
    }

    /** 퇴사자 일괄제외 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ExcludeInactive(@NotBlank @Size(max = 200) String reason, @NotNull Integer version) {
    }

    /** 동기화 실행 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SyncRun(LocalDate baseDate, @NotBlank @Size(max = 200) String reason) {
    }

    /** 저장 전 규칙 미리보기 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SyncPreviewRule(@NotNull @Valid SyncRule syncRule, LocalDate baseDate) {
    }
}
