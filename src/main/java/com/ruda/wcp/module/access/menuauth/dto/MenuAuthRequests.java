package com.ruda.wcp.module.access.menuauth.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menuauth.dto.MenuAuthRequests
 * 프로그램 목적: 메뉴권한 관리(AMM_MENU_AUTH) 요청 DTO 묶음. JSON 은 snake_case, 쿼리 DTO 는 setter 별칭으로 snake_case 를 받는다.
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
public final class MenuAuthRequests {

    public static final int REASON_MIN = 5;
    public static final int REASON_MAX = 200;
    public static final int UNLOCK_REASON_MIN = 10;
    public static final int MAX_ITEMS = 500;

    private MenuAuthRequests() {
    }

    /** 행위. UNMASK 는 tb_author_menu 에 컬럼이 없어 서버가 UNSUPPORTED 로 거부한다. */
    public enum MenuAction { READ, CREATE, UPDATE, DELETE, EXCEL, UNMASK }

    /** 역할 목록 검색 조건. */
    @Getter
    @Setter
    public static class RoleSearch extends PageCondition {
        @Positive
        private Long sysId;
        @Pattern(regexp = "^(SYS|BIZ)$")
        private String roleTypeCode;
        @YesNo
        private String useYn;
        @Size(min = 1, max = 50)
        private String keyword;

        public void setSys_id(Long v) {
            this.sysId = v;
        }

        public void setRole_type_code(String v) {
            this.roleTypeCode = v;
        }

        public void setUse_yn(String v) {
            this.useYn = v;
        }
    }

    /** 보유자 명단 조건. */
    @Getter
    @Setter
    public static class HolderSearch extends PageCondition {
        private LocalDate baseDate;
        @Size(min = 1, max = 50)
        private String keyword;

        public void setBase_date(LocalDate v) {
            this.baseDate = v;
        }
    }

    /** 변경이력 조건(기간 최대 1년). */
    @Getter
    @Setter
    public static class HistorySearch extends PageCondition {
        private LocalDate fromDate;
        private LocalDate toDate;
        @Size(min = 1, max = 50)
        private String actor;

        public void setFrom_date(LocalDate v) {
            this.fromDate = v;
        }

        public void setTo_date(LocalDate v) {
            this.toDate = v;
        }
    }

    /** 메뉴 1건의 목표 권한. actions 가 비면 이 메뉴 권한을 모두 해제한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Item(@NotNull @Positive Long menuId, @NotNull Set<MenuAction> actions) {
    }

    /** 저장 본문: 변경분(diff)만 보낸다. version = 매트릭스 조회 응답의 version(역할 updated_at). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Save(
            @NotNull LocalDateTime version,
            @com.fasterxml.jackson.annotation.JsonAlias("entries") @NotEmpty @Size(max = MAX_ITEMS) @Valid List<Item> items,
            @Size(max = REASON_MAX) String changeReason,
            @Size(max = REASON_MAX) String unlockReason) {
    }

    /** 전체초기화 본문. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Reset(
            @NotNull LocalDateTime version,
            @NotNull @Size(min = 1, max = 50) String confirmCode,
            @NotNull @Size(min = REASON_MIN, max = REASON_MAX) String resetReason,
            @YesNo String includeApi) {
    }

    /** 탭2 시뮬레이션 본문: 저장하지 않고 role_id 의 권한을 items 로 바꿨을 때의 실효 권한을 계산한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Simulate(
            @NotNull @Positive Long sysId,
            LocalDate baseDate,
            @NotNull @Positive Long roleId,
            @NotEmpty @Valid List<Item> items) {
    }
}
