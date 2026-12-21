package com.ruda.wcp.module.access.menu.dto.admin;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.util.CamelHashMap;

/** 메뉴 관리(AMM_MENU_TREE) 응답 DTO 모음 (JSON snake_case). */
public final class MenuAdminResponses {

    private MenuAdminResponses() {
    }

    /** 트리 1행(평면). 화면에서 parent_menu_id 로 트리를 조립한다. eff_use_yn 은 상위가 미사용이면 N. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TreeItem(Long menuId, Long parentMenuId, String menuCode, String menuNm, String menuTypeCode, int menuLevel,
            int sortOrdr, String displayYn, String useYn, String effUseYn, String sysMenuYn, int childCnt, String progCode,
            int version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TreeResult(List<TreeItem> items, int totalCnt, int displayCnt, int hiddenCnt, int unusedCnt) {
    }

    /** 연결 화면 프로그램 요약 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ProgInfo(Long progId, String progCode, String progNm, String screenUrl, List<String> suppActions, int apiCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(Long menuId, Long sysId, Long parentMenuId, String parentMenuNm, String menuCode, String menuNm,
            String menuTypeCode, int menuLevel, String menuUrl, String linkUrl, String iconNm, int sortOrdr, String displayYn,
            String useYn, String sysMenuYn, String menuDesc, int childCnt, ProgInfo prog, int roleCnt, int userCnt,
            String updatedBy, LocalDateTime updatedAt, int version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Warning(String code, String message) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Saved(Long id, int version, int cleanedRoleCnt, List<Warning> warnings) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SortResult(int updatedCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Deleted(Long id) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Availability(boolean available) {
    }

    /** 삭제·미사용·이동 확인창에 보여 줄 영향 건수. newId 는 이동 시 예정 ID(안내용, 저장 시 다시 채번). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Impact(String action, int childCnt, int descendantCnt, int descendantUseCnt, int authorCnt, int userCnt,
            int favoriteCnt, int progCnt, boolean deletable, boolean sysLocked, Long newId, Integer newLevel) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record HistoryItem(Long changeHisId, String actionCode, String beforeVal, String afterVal, String createdBy,
            LocalDateTime createdAt) {
        public static HistoryItem from(CamelHashMap row) {
            return new HistoryItem(row.getLong("changeHisId"), row.getString("actionCode"), row.getString("beforeVal"),
                    row.getString("afterVal"), row.getString("createdBy"), row.getLocalDateTime("createdAt"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ProgramItem(Long progId, String progCode, String progNm, String screenUrl, List<String> suppActions, int apiCnt,
            int linkedMenuCnt) {
    }
}
