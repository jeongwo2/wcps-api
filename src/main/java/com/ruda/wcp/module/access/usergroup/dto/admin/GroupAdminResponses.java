package com.ruda.wcp.module.access.usergroup.dto.admin;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.util.CamelHashMap;

/** 사용자 그룹 관리(UAM_USER_GRP) 응답 DTO 모음 (JSON snake_case, 페이징 래퍼만 프로젝트 공통 camelCase). */
public final class GroupAdminResponses {

    private GroupAdminResponses() {
    }

    /** 목록 1행 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ListItem(Long userGrpId, String grpCode, String grpNm, String grpTypeCode, String bizDivCode, String useYn,
            LocalDate validFrom, LocalDate validTo, int roleCnt, int memberCnt, int inactiveCnt, LocalDateTime updatedAt,
            Integer version) {
        public static ListItem from(CamelHashMap row) {
            return new ListItem(row.getLong("userGroupId"), row.getString("groupCode"), row.getString("groupNm"),
                    GroupTypes.normalize(row.getString("groupTypeCode")), row.getString("bizDivCode"), row.getString("useYn"),
                    row.getLocalDate("validFrom"), row.getLocalDate("validTo"), row.getInt("roleCnt", 0),
                    row.getInt("memberCnt", 0), row.getInt("inactiveCnt", 0), row.getLocalDateTime("updatedAt"),
                    row.getInt("version", 0));
        }
    }

    /** 목록 + 유형별 건수 (페이징 래퍼 키는 PageResponse 와 같다) */
    public record ListResult(List<ListItem> content, long totalCount, @JsonProperty("org_cnt") long orgCnt, @JsonProperty("man_cnt") long manCnt, int page, int size, int totalPages) {
    }

    /** 연결 역할 1행 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RoleItem(Long userGroupAuthId, Long authorGrpId, String authorGrpCode, String authorGrpNm,
            String roleTypeCode, String dataScopeCode, LocalDate validFrom, LocalDate validTo) {
        public static RoleItem from(CamelHashMap row) {
            return new RoleItem(row.getLong("userGroupAuthId"), row.getLong("authorGrpId"), row.getString("authorGrpCode"),
                    row.getString("authorGrpNm"), row.getString("roleTypeCode"), row.getString("dataScopeCode"),
                    row.getLocalDate("validFrom"), row.getLocalDate("validTo"));
        }
    }

    /** 상세: 기본정보 + 연결 역할 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Detail(Long userGrpId, String grpCode, String grpNm, String grpTypeCode, String bizDivCode, String useYn,
            LocalDate validFrom, LocalDate validTo, String description, GroupAdminRequests.SyncRule syncRule,
            LocalDateTime lastSyncAt, String updatedBy, LocalDateTime updatedAt, Integer version, int memberCnt,
            List<RoleItem> roles) {
    }

    /** 구성원 1행 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record MemberItem(Long userGroupMemberId, Long userId, String loginId, String userNm, String deptNm, String dutyCode,
            String userStatusCode, LocalDate validFrom, LocalDate validTo, String joinTypeCode, String joinReason,
            boolean inactive) {
        public static MemberItem from(CamelHashMap row) {
            String status = row.getString("userStatusCode");
            return new MemberItem(row.getLong("userGroupMemberId"), row.getLong("userId"), row.getString("loginId"),
                    row.getString("userNm"), row.getString("deptNm"), row.getString("dutyCode"), status,
                    row.getLocalDate("validFrom"), row.getLocalDate("validTo"), row.getString("joinTypeCode"),
                    row.getString("joinReason"), !"ACTIVE".equals(status));
        }
    }

    /** 구성원 목록 + 퇴사·정지 인원 */
    public record MemberResult(List<MemberItem> content, long totalCount, @JsonProperty("inactive_cnt") long inactiveCnt, int page, int size, int totalPages) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Created(Long userGrpId, Integer version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Saved(Long userGrpId, Integer version, int affectedUserCnt, int clampedCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ExcludeResult(int excludedCnt, Integer version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Availability(boolean available) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DeleteCheck(boolean deletable, int memberCnt, int roleCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Deleted(Long userGrpId) {
    }

    /** 동기화 미리보기 한 사람. change: JOIN(편입) / LEAVE(제외) */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SyncPerson(Long userId, String loginId, String userNm, String deptNm, String change) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SyncPreview(LocalDate baseDate, int currentCnt, int matchedCnt, List<SyncPerson> join, List<SyncPerson> leave,
            int affectedUserCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record RulePreview(int matchedCnt, List<SyncPerson> sample) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SyncResult(int joinedCnt, int leftCnt, Integer version) {
    }

    /** 유효권한 1행: 연결 역할들의 합집합(Y 가 하나라도 있으면 Y), 적용 범위는 가장 넓은 범위 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record EffectivePerm(Long menuId, String menuNm, boolean inquire, boolean create, boolean update, boolean delete,
            boolean export, String dataScopeCode, List<String> roleCodes) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record HistoryItem(Long changeHisId, String actionCode, String targetKey, String beforeVal, String afterVal,
            String createdBy, LocalDateTime createdAt) {
        public static HistoryItem from(CamelHashMap row) {
            return new HistoryItem(row.getLong("changeHisId"), row.getString("actionCode"), row.getString("targetKey"),
                    row.getString("beforeVal"), row.getString("afterVal"), row.getString("createdBy"),
                    row.getLocalDateTime("createdAt"));
        }
    }

    /** 그룹 유형 표기 정리: 인사연동은 ORG, 그 외(기존 PROJECT/TASK/DEPT 포함)는 수동 MAN 으로 본다. */
    public static final class GroupTypes {
        public static final String ORG = "ORG";
        public static final String MAN = "MAN";

        private GroupTypes() {
        }

        public static String normalize(String stored) {
            return ORG.equals(stored) ? ORG : MAN;
        }
    }
}
