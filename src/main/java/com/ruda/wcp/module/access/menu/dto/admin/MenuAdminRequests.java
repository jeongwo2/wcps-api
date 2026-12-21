package com.ruda.wcp.module.access.menu.dto.admin;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 메뉴 관리(AMM_MENU_TREE) 요청 DTO 모음. JSON·쿼리 파라미터는 snake_case. */
public final class MenuAdminRequests {

    public static final String TYPE_GROUP = "GROUP";
    public static final String TYPE_PAGE = "PAGE";
    public static final String TYPE_LINK = "LINK";

    private MenuAdminRequests() {
    }

    /** 등록·수정 공통 본문 (등록은 version 무시, 수정은 menu_code 변경 불가·version 필수). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Save(
            @Positive Long sysId,
            @Positive Long parentMenuId,
            @NotBlank @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,19}$") String menuCode,
            @NotBlank @Size(max = 100) String menuNm,
            @NotBlank @Pattern(regexp = "^(GROUP|PAGE|LINK)$") String menuTypeCode,
            @Positive Long progId,
            @Size(max = 255) @Pattern(regexp = "^(/[A-Za-z0-9._~!$&'()*+,;=:@%/\\-]*)?$") String menuUrl,
            @Size(max = 255) String linkUrl,
            @Size(max = 50) @Pattern(regexp = "^[a-z0-9-]*$") String iconNm,
            @Min(0) @Max(9999) Integer sortOrdr,
            @YesNo String displayYn,
            @YesNo String useYn,
            @Size(max = 300) String menuDesc,
            @YesNo String sysMenuYn,
            @Size(max = 200) String changeReason,
            Integer version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SortItem(@NotNull @Positive Long menuId, @NotNull Integer version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SortGroup(@Positive Long parentMenuId, @NotEmpty @Size(max = 999) List<@Valid SortItem> items) {
    }

    /** 순서 저장: 부모별 형제 전체(최종 순서)를 보낸다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Sort(@NotNull @Positive Long sysId, @NotEmpty @Size(max = 50) List<@Valid SortGroup> groups) {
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

        @JsonIgnore
        public LocalDate getToNext() {
            return to == null ? null : to.plusDays(1);
        }

        public void setAction_code(String value) {
            this.actionCode = value;
        }
    }

    /** 프로그램(화면) 선택 팝업 조회 조건 */
    @Getter
    @Setter
    public static class ProgramSearch extends PageCondition {
        @NotNull
        @Positive
        private Long sysId;
        @Size(max = 50)
        private String keyword;
        private boolean hideLinked;

        public String getKeywordTrimmed() {
            return keyword == null || keyword.isBlank() ? null : keyword.trim();
        }

        public void setSys_id(Long value) {
            this.sysId = value;
        }

        public void setHide_linked(boolean value) {
            this.hideLinked = value;
        }
    }
}
