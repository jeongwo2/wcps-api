package com.ruda.wcp.module.access.userrole.dto.admin;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.userrole.dto.admin.UserAuthAdminResponses
 * 프로그램 목적: 권한별 사용자 관리(AMM_MAP_USR) 응답 DTO 묶음 (snake_case)
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
public final class UserAuthAdminResponses {

    private UserAuthAdminResponses() {
    }

    /** 사용자 목록 1행. min_days_left 는 유효 개인 예외 중 가장 가까운 종료일까지 남은 일수(없으면 null). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UserItem(Long userId, String loginId, String userNm, String deptNm, String userTypeCode, String acctStatus,
            Integer minDaysLeft, boolean revokeNeeded) {
    }

    /** 목록 + 배지 건수. expiring_cnt·revoke_needed_cnt 는 만료임박 필터를 뺀 같은 조건의 전체 건수. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UserList(List<UserItem> items, long totalCount, int page, int size, int expiringCnt, int revokeNeededCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UserHeader(Long userId, String loginId, String userNm, String deptNm, String userTypeCode, String acctStatus,
            LocalDate acctValidTo, String mainDeptNm, List<String> concurrentDepts) {
    }

    /** 개인 예외 1행. status: ACTIVE/EXPIRING(D-7 이내)/PLANNED(시작 전)/ENDED(종료). held_by_group=Y 면 그룹 중복 경고. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PersonalItem(Long userAuthorId, Long sysId, Long authorGrpId, String authorGrpCode, String authorGrpNm,
            String dataScopeCode, LocalDate validFrom, LocalDate validTo, Integer dDay, String status, String grantReason,
            String grantedBy, String heldByGroup, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record InheritedItem(Long userGroupId, String groupCode, String groupNm, String joinTypeCode, Long authorGrpId,
            String authorGrpCode, String authorGrpNm, String dataScopeCode, LocalDate validFrom, LocalDate validTo) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(UserHeader user, List<PersonalItem> personal, List<InheritedItem> inherited, LocalDate serverDate) {
    }

    /** 예외역할 추가 팝업용 역할 1행. held_by: GROUP(그룹 보유)/PERSONAL(개인 보유, 기간 겹침)/null(미부여). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RoleOption(Long authorGrpId, String authorGrpCode, String authorGrpNm, String defaultScope, String heldBy) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SaveResult(int grantedCount, int updatedCount, int revokedCount) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RevokeAllResult(int revokedCount) {
    }

    /** 복사 결과. results 는 대상자·역할별 처리 결과(SUCCESS/DUPLICATE/EXPIRED/FAIL). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CopyResult(int successCnt, int duplicateCnt, int expiredCnt, int failCnt, List<CopyLine> results) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CopyLine(Long targetUserId, Long authorGrpId, String result, String message) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EffectiveRole(Long authorGrpId, String authorGrpCode, String authorGrpNm, String sourceType, String dataScopeCode,
            LocalDate validFrom, LocalDate validTo) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AllowedDept(Long deptId, String deptNm, String mainYn) {
    }

    /** 메뉴별 OR 합산 권한. sources 는 허용 출처(PERSONAL, GROUP, 둘 다면 GROUP+PERSONAL). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EffectiveMenu(Long menuId, String menuCode, String menuNm, Long parentMenuId, String inquireYn, String createYn,
            String updateYn, String deleteYn, String exportYn, String sources) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Effective(LocalDate baseDate, List<EffectiveRole> roles, String effectiveDataScope, List<AllowedDept> allowedDepts,
            List<EffectiveMenu> menus) {
    }
}
