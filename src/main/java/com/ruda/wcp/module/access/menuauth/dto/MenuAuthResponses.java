package com.ruda.wcp.module.access.menuauth.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.module.access.menuauth.dto.MenuAuthRequests.MenuAction;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menuauth.dto.MenuAuthResponses
 * 프로그램 목적: 메뉴권한 관리(AMM_MENU_AUTH) 응답 DTO 묶음 (snake_case)
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
public final class MenuAuthResponses {

    private MenuAuthResponses() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RoleItem(Long roleId, String roleCode, String roleNm, String roleTypeCode, String sysDfltYn, String useYn,
            int menuCnt, int userCnt, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RoleList(List<RoleItem> items, long totalCount, int page, int size, int sysCnt, int bizCnt) {
    }

    /** 메뉴 트리 1행. protectedYn=Y(sys_menu_yn)는 시스템 메뉴, suppActions 는 이 메뉴가 지원하는 행위. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MenuNode(Long menuId, Long parentMenuId, String menuNm, String menuTypeCode, String displayYn, String protectedYn,
            int sortOrdr, List<MenuAction> suppActions) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MatrixItem(Long menuId, List<MenuAction> actions) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Matrix(Long roleId, String roleCode, String roleNm, String sysDfltYn, String useYn, String dataScopeCode,
            LocalDateTime version, String lastUpdatedBy, LocalDateTime lastUpdatedAt, List<MatrixItem> items) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SaveResult(int updatedCnt, LocalDateTime version, int affectedUserCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ResetResult(int deletedMenuCnt, int deletedApiCnt, LocalDateTime version, int affectedUserCnt) {
    }

    /** 보유자 1건. 성명·로그인ID 는 항상 마스킹한다(마스킹 해제 권한 컬럼이 없음). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Holder(Long userId, String loginId, String userNm, String deptNm, String sourceType, String groupNm,
            LocalDate validFrom, LocalDate validTo, String statusCode) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record HolderList(List<Holder> items, long totalCount, int page, int size, int directCnt, int groupCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record HistoryItem(Long changeHisId, LocalDateTime createdAt, String createdBy, String actionCode, String targetNm,
            String beforeVal, String afterVal, String changeReason) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record HistoryList(List<HistoryItem> items, long totalCount, int page, int size) {
    }

    /** 시뮬레이션 메뉴 1행: before/after 는 허용 행위 목록. 변한 메뉴만 담는다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SimulatedMenu(Long menuId, String menuNm, List<MenuAction> before, List<MenuAction> after) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Simulation(Long userId, Long roleId, boolean holdsRole, LocalDate baseDate, List<SimulatedMenu> changedMenus) {
    }
}
