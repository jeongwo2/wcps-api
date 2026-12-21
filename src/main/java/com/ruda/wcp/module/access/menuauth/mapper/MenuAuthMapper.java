package com.ruda.wcp.module.access.menuauth.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.menuauth.dto.MenuAuthRequests;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menuauth.mapper.MenuAuthMapper
 * 프로그램 목적: 메뉴권한 관리(AMM_MENU_AUTH) 역할 목록·메뉴 트리·매트릭스·보유자·이력 SQL 인터페이스
 * 연결 XML  : resources/mapper/access/menuauth/MenuAuthMapper.xml
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface MenuAuthMapper {

    List<CamelHashMap> selectRoleList(@Param("c") MenuAuthRequests.RoleSearch condition, @Param("baseDate") LocalDate baseDate);

    int countRoles(@Param("c") MenuAuthRequests.RoleSearch condition);

    List<CamelHashMap> selectRoleTypeCounts(@Param("c") MenuAuthRequests.RoleSearch condition);

    Optional<CamelHashMap> selectRole(@Param("roleId") Long roleId);

    Optional<CamelHashMap> selectRoleForUpdate(@Param("roleId") Long roleId);

    int updateRoleVersion(@Param("roleId") Long roleId, @Param("version") LocalDateTime version, @Param("actor") String actor);

    List<CamelHashMap> selectMenusBySystem(@Param("sysId") Long sysId);

    List<CamelHashMap> selectRoleMatrix(@Param("roleId") Long roleId, @Param("sysId") Long sysId);

    List<CamelHashMap> selectMatrixByRoles(@Param("roleIds") List<Long> roleIds, @Param("sysId") Long sysId);

    int insertAuthorMenu(@Param("roleId") Long roleId, @Param("menuId") Long menuId, @Param("p") CamelHashMap perm, @Param("actor") String actor);

    int updateAuthorMenu(@Param("roleId") Long roleId, @Param("menuId") Long menuId, @Param("p") CamelHashMap perm, @Param("actor") String actor);

    int deleteAuthorMenus(@Param("roleId") Long roleId, @Param("menuIds") List<Long> menuIds);

    int deleteAllAuthorMenus(@Param("roleId") Long roleId, @Param("sysId") Long sysId);

    int deleteAuthorProgs(@Param("roleId") Long roleId, @Param("sysId") Long sysId);

    int countRoleHolders(@Param("roleId") Long roleId, @Param("baseDate") LocalDate baseDate);

    int countRoleHoldersBySource(@Param("roleId") Long roleId, @Param("baseDate") LocalDate baseDate, @Param("source") String source);

    List<CamelHashMap> selectRoleHolders(@Param("roleId") Long roleId, @Param("c") MenuAuthRequests.HolderSearch condition,
            @Param("baseDate") LocalDate baseDate);

    int countRoleHolderRows(@Param("roleId") Long roleId, @Param("c") MenuAuthRequests.HolderSearch condition, @Param("baseDate") LocalDate baseDate);

    List<CamelHashMap> selectMatrixHistory(@Param("roleId") Long roleId, @Param("c") MenuAuthRequests.HistorySearch condition);

    int countMatrixHistory(@Param("roleId") Long roleId, @Param("c") MenuAuthRequests.HistorySearch condition);
}
