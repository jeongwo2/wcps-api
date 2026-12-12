package com.ruda.wcp.module.access.userrole.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityExportRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityHistorySearchRequest;
import com.ruda.wcp.module.access.userrole.model.UserAuthority;
import com.ruda.wcp.module.access.userrole.model.UserAuthorityHistory;

/** 사용자별 권한(tb_user_author)·변경 이력(tb_user_author_his) SQL. 조회는 CamelHashMap, 등록·수정은 모델 파라미터. */
@Mapper
public interface UserAuthorityMapper {

    /** 사용자 헤더(부서명·상태 포함). */
    Optional<CamelHashMap> selectUserHeader(@Param("userId") Long userId);

    /** 사용자의 부여된 권한 목록 (시스템·권한그룹 결합). sysId 가 있으면 해당 시스템만. */
    List<CamelHashMap> selectUserAuthorities(@Param("userId") Long userId, @Param("sysId") Long sysId);

    /** 권한그룹의 시스템·사용 상태. */
    Optional<CamelHashMap> selectRoleGroup(@Param("authorGrpId") Long authorGrpId);

    /** 특정 시스템의 사용 중 권한그룹 + 대상 사용자 부여 여부(granted). */
    List<CamelHashMap> selectSystemRoleGroups(@Param("sysId") Long sysId, @Param("userId") Long userId);

    /** 매핑 1건 (존재 확인·이전 기간 조회·소유 검증). */
    Optional<CamelHashMap> selectUserAuthority(@Param("userAuthorId") Long userAuthorId);

    /** 동일 (사용자, 시스템, 권한그룹) 매핑 건수 (중복 부여 방지). */
    int countDuplicateAuthority(@Param("userId") Long userId, @Param("sysId") Long sysId,
            @Param("authorGrpId") Long authorGrpId);

    /** 사용 중인 시스템 건수 (GRANT 대상 시스템 검증). */
    int countActiveSystem(@Param("sysId") Long sysId);

    /** 해당 시스템에 속한 사용 중 권한그룹 건수 (GRANT 대상 권한그룹 검증). */
    int countActiveRoleGroupInSystem(@Param("sysId") Long sysId, @Param("authorGrpId") Long authorGrpId);

    /** 사용 중인 사용자 건수 (대상 사용자 검증). */
    int countActiveUser(@Param("userId") Long userId);

    int insertUserAuthority(UserAuthority userAuthority);

    /** 유효기간 변경 (version = updated_at 일치 시만). 0 이면 대상 없음 또는 다른 사용자가 먼저 변경. */
    int updateUserAuthorityPeriod(@Param("userAuthorId") Long userAuthorId, @Param("validFrom") LocalDate validFrom,
            @Param("validTo") LocalDate validTo, @Param("updatedBy") String updatedBy,
            @Param("version") LocalDateTime version);

    /** 권한 회수(삭제) (version = updated_at 일치 시만). 0 이면 대상 없음 또는 다른 사용자가 먼저 변경. */
    int deleteUserAuthority(@Param("userAuthorId") Long userAuthorId, @Param("version") LocalDateTime version);

    /** 저장 후 사용자 권한의 최신 버전(= 남은 매핑의 max updated_at). 없으면 null. */
    LocalDateTime selectMaxVersion(@Param("userId") Long userId);

    /** 변경 이력 일괄 저장 (변경 1건당 1행). */
    int insertHistories(@Param("histories") List<UserAuthorityHistory> histories);

    /** 복사 원본 사용자의 선택 권한 행 (user_author_id 가 원본 소유인 것만). */
    List<CamelHashMap> selectAuthoritiesByIds(@Param("sourceUserId") Long sourceUserId,
            @Param("authorityIds") List<Long> authorityIds);

    List<CamelHashMap> selectHistory(@Param("userId") Long userId,
            @Param("cond") UserAuthorityHistorySearchRequest cond);

    long countHistory(@Param("userId") Long userId, @Param("cond") UserAuthorityHistorySearchRequest cond);

    /** 엑셀 다운로드용 사용자 권한 평면 목록 (선택 사용자 또는 검색 조건). */
    List<CamelHashMap> selectAuthorityExportList(UserAuthorityExportRequest request);
}
