package com.ruda.wcp.module.access.menu.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.menu.dto.admin.MenuAdminRequests;

/** 메뉴 관리(AMM_MENU_TREE) 확장 Mapper: 트리·상세 집계, version 낙관적 잠금 저장, 화면 프로그램 연결, 영향 건수, 이력. */
@Mapper
public interface MenuAdminMapper {

    List<CamelHashMap> selectTree(@Param("sysId") Long sysId);

    Optional<CamelHashMap> selectDetail(@Param("menuId") Long menuId);

    Optional<CamelHashMap> selectScreenProgram(@Param("menuId") Long menuId);

    Optional<CamelHashMap> selectProgramInfo(@Param("progId") Long progId);

    int countProgramLinkedMenus(@Param("progId") Long progId, @Param("excludeMenuId") Long excludeMenuId);

    int countRoles(@Param("menuId") Long menuId);

    int countUsers(@Param("menuId") Long menuId);

    int countApiLinks(@Param("menuId") Long menuId);

    int insertMenu(@Param("m") CamelHashMap menu);

    int updateMenu(@Param("m") CamelHashMap menu, @Param("version") Integer version);

    int updateSortVersioned(@Param("menuId") Long menuId, @Param("sortOrdr") int sortOrdr, @Param("version") Integer version,
            @Param("actor") String actor);

    int deleteScreenProgramLinks(@Param("menuId") Long menuId);

    int insertMenuProg(@Param("menuId") Long menuId, @Param("progId") Long progId, @Param("actor") String actor);

    int countRolesWithButtons(@Param("menuId") Long menuId, @Param("f") CamelHashMap flags);

    int clearAuthorButtons(@Param("menuId") Long menuId, @Param("f") CamelHashMap flags, @Param("actor") String actor);

    int deleteAuthorMenus(@Param("menuId") Long menuId);

    int deleteFavorites(@Param("menuId") Long menuId);

    int deleteAllProgLinks(@Param("menuId") Long menuId);

    List<CamelHashMap> selectHistories(@Param("menuCode") String menuCode, @Param("c") MenuAdminRequests.HistorySearch condition);

    long countHistories(@Param("menuCode") String menuCode, @Param("c") MenuAdminRequests.HistorySearch condition);

    List<CamelHashMap> selectPrograms(@Param("c") MenuAdminRequests.ProgramSearch condition);

    long countPrograms(@Param("c") MenuAdminRequests.ProgramSearch condition);
}
