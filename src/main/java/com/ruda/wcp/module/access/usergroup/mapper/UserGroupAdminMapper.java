package com.ruda.wcp.module.access.usergroup.mapper;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests;

/** 사용자 그룹 관리(UAM_USER_GRP) 원스톱 저장·동기화·유효권한 Mapper. 기존 UserGroupMapper 와 같은 테이블을 쓴다. */
@Mapper
public interface UserGroupAdminMapper {

    // ---------------------------------------------------------------- 조회
    List<CamelHashMap> selectList(@Param("c") GroupAdminRequests.Search condition, @Param("base") LocalDate base);

    long countList(@Param("c") GroupAdminRequests.Search condition);

    /** 조건에 맞는 그룹의 유형별 건수: orgCnt, manCnt */
    CamelHashMap selectTypeCounts(@Param("c") GroupAdminRequests.Search condition);

    List<CamelHashMap> selectExportList(@Param("c") GroupAdminRequests.Search condition, @Param("base") LocalDate base,
            @Param("maxRows") int maxRows);

    Optional<CamelHashMap> selectDetail(@Param("groupId") Long groupId, @Param("base") LocalDate base);

    /** 그룹 행 잠금(구성원 경합·동기화 직렬화). */
    Optional<CamelHashMap> selectGroupForUpdate(@Param("groupId") Long groupId);

    List<CamelHashMap> selectRoles(@Param("groupId") Long groupId, @Param("base") LocalDate base);

    List<CamelHashMap> selectMembers(@Param("groupId") Long groupId, @Param("c") GroupAdminRequests.MemberSearch condition);

    long countMembers(@Param("groupId") Long groupId, @Param("c") GroupAdminRequests.MemberSearch condition);

    long countInactiveMembers(@Param("groupId") Long groupId, @Param("base") LocalDate base);

    /** 현재 유효 구성원 행(퇴사·정지 여부 포함): userGroupMemberId, userId, validFrom, validTo, userStatusCode */
    List<CamelHashMap> selectActiveMembers(@Param("groupId") Long groupId, @Param("base") LocalDate base);

    Optional<CamelHashMap> selectMember(@Param("groupId") Long groupId, @Param("memberId") Long memberId);

    int countMemberOverlap(@Param("groupId") Long groupId, @Param("userId") Long userId, @Param("from") LocalDate from,
            @Param("to") LocalDate to, @Param("excludeId") Long excludeId, @Param("minDate") LocalDate minDate,
            @Param("maxDate") LocalDate maxDate);

    int countActiveMembers(@Param("groupId") Long groupId, @Param("base") LocalDate base);

    int countAllMembers(@Param("groupId") Long groupId);

    int countActiveRoles(@Param("groupId") Long groupId, @Param("base") LocalDate base);

    int countUnexpiredMembers(@Param("groupId") Long groupId, @Param("base") LocalDate base);

    int countUnexpiredRoles(@Param("groupId") Long groupId, @Param("base") LocalDate base);

    /** 활성 역할 연결 1건: userGroupAuthId, validFrom. 없으면 empty. */
    Optional<CamelHashMap> selectActiveRoleLink(@Param("groupId") Long groupId, @Param("authorGrpId") Long authorGrpId,
            @Param("base") LocalDate base);

    /** 역할 정보: roleTypeCode, useYn */
    Optional<CamelHashMap> selectRoleInfo(@Param("authorGrpId") Long authorGrpId);

    int countUsableUser(@Param("userId") Long userId);

    // ---------------------------------------------------------------- 변경
    int insertGroup(@Param("g") CamelHashMap group);

    int updateGroup(@Param("g") CamelHashMap group, @Param("version") Integer version);

    /** 내용 변경 없이 버전만 올린다(동기화·퇴사자 제외). */
    int touchVersion(@Param("groupId") Long groupId, @Param("version") Integer version, @Param("actor") String actor);

    int updateLastSync(@Param("groupId") Long groupId, @Param("actor") String actor);

    int deleteGroup(@Param("groupId") Long groupId, @Param("version") Integer version);

    int deleteGroupMembers(@Param("groupId") Long groupId);

    int deleteGroupRoles(@Param("groupId") Long groupId);

    int deleteFutureMembersAfter(@Param("groupId") Long groupId, @Param("newValidTo") LocalDate newValidTo);

    int clampMemberPeriods(@Param("groupId") Long groupId, @Param("newValidTo") LocalDate newValidTo, @Param("actor") String actor);

    int insertMember(@Param("m") CamelHashMap member);

    int updateMemberPeriod(@Param("groupId") Long groupId, @Param("memberId") Long memberId, @Param("from") LocalDate from,
            @Param("to") LocalDate to, @Param("actor") String actor);

    int closeMember(@Param("groupId") Long groupId, @Param("memberId") Long memberId, @Param("closeDate") LocalDate closeDate,
            @Param("actor") String actor);

    int deleteMember(@Param("groupId") Long groupId, @Param("memberId") Long memberId);

    int insertRoleLink(@Param("a") CamelHashMap link);

    int updateRoleScope(@Param("linkId") Long linkId, @Param("scope") String scope, @Param("actor") String actor);

    int closeRoleLink(@Param("linkId") Long linkId, @Param("closeDate") LocalDate closeDate, @Param("actor") String actor);

    int deleteRoleLink(@Param("linkId") Long linkId);

    // ---------------------------------------------------------------- 동기화·권한·이력

    List<Long> selectDeptIdsUnder(@Param("paths") Collection<String> paths);

    List<String> selectDeptPathStrings(@Param("ids") Collection<Long> ids);

    List<Long> selectSyncTargets(@Param("deptIds") Collection<Long> deptIds, @Param("includeConcurrent") boolean includeConcurrent,
            @Param("dutyCodes") Collection<String> dutyCodes, @Param("positionCodes") Collection<String> positionCodes,
            @Param("base") LocalDate base);

    List<CamelHashMap> selectUserBriefs(@Param("ids") Collection<Long> ids);

    List<Long> selectOrgGroupIds();

    List<CamelHashMap> selectEffectiveRows(@Param("groupId") Long groupId, @Param("base") LocalDate base,
            @Param("sysId") Long sysId, @Param("keyword") String keyword);

    List<CamelHashMap> selectHistories(@Param("groupId") Long groupId, @Param("c") GroupAdminRequests.HistorySearch condition);

    long countHistories(@Param("groupId") Long groupId, @Param("c") GroupAdminRequests.HistorySearch condition);
}
