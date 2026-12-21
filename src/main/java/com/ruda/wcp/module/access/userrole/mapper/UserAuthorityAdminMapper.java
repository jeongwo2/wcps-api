package com.ruda.wcp.module.access.userrole.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.userrole.dto.admin.UserAuthAdminRequests;

/**
 * 권한별 사용자 관리(AMM_MAP_USR) 전용 조회·갱신 SQL.
 * 등록·기간변경·삭제·이력 INSERT 는 기존 UserAuthorityMapper 를 재사용하고, 여기서는 목록·상속·실효 권한·만료 배치와
 * 이 화면 규칙(겹침·그룹 보유·종료일 지정 회수)에 필요한 SQL 만 둔다. 조회 결과는 CamelHashMap.
 */
@Mapper
public interface UserAuthorityAdminMapper {

    /** 사용자 목록(페이징). 정렬은 XML 의 choose 화이트리스트. */
    List<CamelHashMap> selectUsers(@Param("c") UserAuthAdminRequests.UserSearch condition, @Param("today") LocalDate today,
            @Param("limit") LocalDate expiringLimit,
            @Param("withExpiring") boolean withExpiring);

    long countUsers(@Param("c") UserAuthAdminRequests.UserSearch condition, @Param("today") LocalDate today,
            @Param("limit") LocalDate expiringLimit,
            @Param("withExpiring") boolean withExpiring);

    /** 만료임박 필터를 뺀 같은 조건의 만료임박(limit 이내)·회수필요 사용자 수. */
    CamelHashMap selectUserBadgeCounts(@Param("c") UserAuthAdminRequests.UserSearch condition, @Param("today") LocalDate today,
            @Param("limit") LocalDate expiringLimit,
            @Param("withExpiring") boolean withExpiring);

    /** 사용자 상세 헤더(유형·계정 만료일 포함). */
    Optional<CamelHashMap> selectUserDetail(@Param("userId") Long userId);

    /** 저장 직렬화를 위한 사용자 행 잠금(FOR UPDATE). */
    Optional<CamelHashMap> selectUserForUpdate(@Param("userId") Long userId);

    /** 기준일에 유효한 겸직 부서와 주소속 부서. */
    List<CamelHashMap> selectEffectiveDepts(@Param("userId") Long userId, @Param("baseDate") LocalDate baseDate);

    /** 개인 예외 목록(종료 후 since 이후까지). sysId 가 있으면 해당 시스템만. */
    List<CamelHashMap> selectPersonalAuthorities(@Param("userId") Long userId, @Param("sysId") Long sysId,
            @Param("since") LocalDate since);

    /** 기준일에 유효한 그룹 상속 역할. */
    List<CamelHashMap> selectInheritedAuthorities(@Param("userId") Long userId, @Param("sysId") Long sysId,
            @Param("baseDate") LocalDate baseDate);

    /** 시스템의 사용 중 역할 + 사용자 보유 상태(GROUP/PERSONAL/null). */
    List<CamelHashMap> selectRoleOptions(@Param("sysId") Long sysId, @Param("userId") Long userId, @Param("today") LocalDate today,
            @Param("farFuture") LocalDate farFuture);

    /** 기간이 겹치는 그룹 보유 건수. */
    int countGroupHeld(@Param("userId") Long userId, @Param("sysId") Long sysId, @Param("authorGrpId") Long authorGrpId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 기간이 겹치는 개인 예외 건수(excludeId 는 연장 대상 자신). */
    int countPersonalOverlap(@Param("userId") Long userId, @Param("sysId") Long sysId, @Param("authorGrpId") Long authorGrpId,
            @Param("from") LocalDate from, @Param("to") LocalDate to, @Param("excludeId") Long excludeId);

    /** 같은 사용자·권한그룹의 기존 매핑(DB 유일 제약 uk_tb_user_author 때문에 종료된 행은 재사용한다). */
    List<CamelHashMap> selectMappingByRole(@Param("userId") Long userId, @Param("authorGrpId") Long authorGrpId);

    int updateUserAuthorityReuse(@Param("userAuthorId") Long userAuthorId, @Param("sysId") Long sysId, @Param("validFrom") LocalDate validFrom,
            @Param("validTo") LocalDate validTo, @Param("grantReason") String grantReason, @Param("dataScopeCode") String dataScopeCode,
            @Param("updatedBy") String updatedBy);

    /** 시작된 권한을 종료일 지정으로 회수(만료 감사 기록 완료 처리 포함). 0 이면 대상 없음 또는 동시 변경. */
    int updateUserAuthorityEnd(@Param("userAuthorId") Long userAuthorId, @Param("validTo") LocalDate validTo,
            @Param("updatedBy") String updatedBy, @Param("version") LocalDateTime version);

    /** 일괄회수 대상(종료되지 않은 개인 예외). sysId 가 없으면 전체 시스템. */
    List<CamelHashMap> selectRevokeAllTargets(@Param("userId") Long userId, @Param("sysId") Long sysId, @Param("today") LocalDate today);

    List<CamelHashMap> selectEffectiveRoles(@Param("userId") Long userId, @Param("sysId") Long sysId, @Param("baseDate") LocalDate baseDate);

    List<CamelHashMap> selectEffectiveMenus(@Param("userId") Long userId, @Param("sysId") Long sysId, @Param("baseDate") LocalDate baseDate);

    /** 종료됐지만 만료 감사가 아직 기록되지 않은 개인 예외(배치용). */
    List<CamelHashMap> selectExpiredUnlogged(@Param("today") LocalDate today, @Param("limit") int limit);

    int markExpireLogged(@Param("ids") List<Long> ids);
}
