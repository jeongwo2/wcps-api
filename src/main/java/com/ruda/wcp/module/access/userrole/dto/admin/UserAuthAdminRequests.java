package com.ruda.wcp.module.access.userrole.dto.admin;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.module.access.userrole.dto.request.AuthorityAction;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.userrole.dto.admin.UserAuthAdminRequests
 * 프로그램 목적: 권한별 사용자 관리(AMM_MAP_USR) 요청 DTO 묶음 (사용자 검색, 일괄 저장, 일괄회수, 권한복사)
 *  - JSON·쿼리 파라미터는 snake_case. 쿼리 DTO 는 setter 별칭(setXxx_yy)으로 snake_case 를 받는다.
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
public final class UserAuthAdminRequests {

    public static final String USER_TYPE_PATTERN = "^(ALL|EMPLOYEE|NON_EMP)$";
    public static final String SCOPE_PATTERN = "^(ALL|DIV|DEPT|SELF)$";
    public static final int REASON_MIN = 5;
    public static final int REASON_MAX = 500;
    public static final int COPY_TARGET_MAX = 50;

    private UserAuthAdminRequests() {
    }

    /** 사용자 목록 검색 조건. 정렬은 화이트리스트(expiring/user_nm)로만 받는다. */
    @Getter
    @Setter
    public static class UserSearch extends PageCondition {
        @Positive
        private Long deptId;
        @Pattern(regexp = USER_TYPE_PATTERN)
        private String userTypeCode = "ALL";
        @Pattern(regexp = "^[A-Z_]{1,20}$")
        private String acctStatus;
        /** 만료임박 기준 일수(1~30). 지정하면 해당 일수 이내 종료 예정 개인 예외 보유자만 */
        @jakarta.validation.constraints.Min(1)
        @jakarta.validation.constraints.Max(30)
        private Integer expiringDays;
        @Positive
        private Long authorGrpId;
        @Size(min = 2, max = 50)
        private String keyword;
        @Pattern(regexp = "^(expiring|user_nm)$")
        private String sort = "expiring";

        public void setDept_id(Long v) {
            this.deptId = v;
        }

        public void setUser_type_code(String v) {
            this.userTypeCode = v;
        }

        public void setAcct_status(String v) {
            this.acctStatus = v;
        }

        public void setExpiring_days(Integer v) {
            this.expiringDays = v;
        }

        public void setAuthor_grp_id(Long v) {
            this.authorGrpId = v;
        }
    }

    /** 일괄 저장 본문. 처리 순서는 서버가 회수 → 연장 → 추가로 정한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Save(
            @NotNull @Size(min = REASON_MIN, max = REASON_MAX) String requestReason,
            @NotEmpty @Size(max = 100) @Valid List<Change> changes) {
    }

    /** 변경 1건. GRANT: sys_id·author_grp_id·valid_from·valid_to·grant_reason, UPDATE_PERIOD: user_author_id·valid_to·version, REVOKE: user_author_id·version. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Change(
            @NotNull AuthorityAction action,
            @Positive Long sysId,
            @Positive Long authorGrpId,
            @Positive Long userAuthorId,
            @Pattern(regexp = SCOPE_PATTERN) String dataScopeCode,
            LocalDate validFrom,
            LocalDate validTo,
            @Size(max = 500) String grantReason,
            @Size(max = 500) String reason,
            /** 대상 행 낙관적 잠금 값(상세의 version = updated_at) */
            LocalDateTime version) {
    }

    /** 일괄회수 본문. sys_id 가 없으면 전체 시스템. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RevokeAll(
            @Positive Long sysId,
            @NotNull @Size(min = REASON_MIN, max = REASON_MAX) String reason) {
    }

    /** 타 직원 권한복사 본문. 원본의 개인 예외 중 선택한 것을 새 기간으로 대상자들에게 부여한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Copy(
            @NotNull @Positive Long sourceUserId,
            @NotEmpty @Size(max = COPY_TARGET_MAX) List<@Positive Long> targetUserIds,
            @NotEmpty @Size(max = 50) List<@Positive Long> authorityIds,
            @NotNull LocalDate validFrom,
            @NotNull LocalDate validTo,
            @NotNull @Size(min = REASON_MIN, max = REASON_MAX) String reason) {
    }

    /** 엑셀 다운로드 본문. 사유 필수(개인정보 접근 이력에 기록). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Export(
            @Size(max = 1000) List<@Positive Long> userIds,
            @Positive Long deptId,
            @Size(max = 50) String keyword,
            @Pattern(regexp = "^[A-Z_]{1,20}$") String statusCode,
            @NotNull @Size(min = REASON_MIN, max = REASON_MAX) String reason) {
    }

    /** 실효 권한 조회 조건. base_date 가 없으면 오늘. */
    @Getter
    @Setter
    public static class EffectiveSearch {
        @NotNull
        @Positive
        private Long sysId;
        private LocalDate baseDate;

        public void setSys_id(Long v) {
            this.sysId = v;
        }

        public void setBase_date(LocalDate v) {
            this.baseDate = v;
        }
    }
}
