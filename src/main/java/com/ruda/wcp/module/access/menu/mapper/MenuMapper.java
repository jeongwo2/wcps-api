package com.ruda.wcp.module.access.menu.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.menu.model.Menu;

/** 메뉴 관리 SQL (resources/mapper/access/menu/MenuMapper.xml). 조회는 CamelHashMap, 등록·수정은 Menu 모델. */
@Mapper
public interface MenuMapper {

    /** 시스템 행을 일정한 순서로 잠가 여러 시스템의 9자리 PK 발급 충돌을 막는다. */
    List<Long> lockMenuNamespace();

    /**
     * 메소드명 : selectAllMenuIds
     * 하는 일  : All Menu Ids 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @return 조회 목록
     * <pre>
     *  [사용처] MenuService 에서 호출
     * </pre>
     */
    List<Long> selectAllMenuIds();

    /** 화면의 예정 ID 안내용 조회. 실제 채번은 등록 트랜잭션에서 다시 수행한다. */
    List<Long> selectAllMenuIdsSnapshot();

    /**
     * 메소드명 : cloneMenuId
     * 하는 일  : clone Menu Id 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param sysId SQL #{sysId} 에 바인딩되는 값
     * @param oldId SQL #{oldId} 에 바인딩되는 값
     * @param newId SQL #{newId} 에 바인딩되는 값
     * @param parentId SQL #{parentId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] MenuService 에서 호출
     * </pre>
     */
    int cloneMenuId(@Param("sysId") Long sysId, @Param("oldId") Long oldId,
            @Param("newId") Long newId, @Param("parentId") Long parentId);

    int moveMenuParents(@Param("oldId") Long oldId, @Param("newId") Long newId);
    int moveAuthorReferences(@Param("oldId") Long oldId, @Param("newId") Long newId);
    int moveProgramReferences(@Param("oldId") Long oldId, @Param("newId") Long newId);
    int moveFavoriteReferences(@Param("oldId") Long oldId, @Param("newId") Long newId);
    int moveAuditReferences(@Param("oldId") Long oldId, @Param("newId") Long newId);
    int restoreMenuCode(@Param("newId") Long newId, @Param("code") String code);

    /** 시스템의 전체 메뉴 (상위 → 정렬 순서). 트리·검색·순환 검사·순서 변경 검증에 공통 사용. */
    List<CamelHashMap> selectMenuList(@Param("sysId") Long sysId);

    Optional<CamelHashMap> selectMenu(@Param("sysId") Long sysId, @Param("menuId") Long menuId);

    int countMenuCode(@Param("sysId") Long sysId, @Param("menuCode") String menuCode,
            @Param("excludeMenuId") Long excludeMenuId);

    int insertMenu(Menu menu);

    /** version(updated_at)이 일치할 때만 수정. 0 이면 대상 없음 또는 다른 사용자가 먼저 수정. */
    int updateMenu(@Param("menu") Menu menu, @Param("version") LocalDateTime version);

    LocalDateTime selectMenuVersion(@Param("menuId") Long menuId);

    /** 목록 순서대로 sort_ordr 를 1부터 다시 매긴다. */
    int updateSortOrders(@Param("sysId") Long sysId, @Param("menuIds") List<Long> menuIds,
            @Param("updatedBy") String updatedBy);

    int countChildMenus(@Param("menuId") Long menuId);

    int countMenuAuthor(@Param("menuId") Long menuId);

    int countMenuFavorite(@Param("menuId") Long menuId);

    int countMenuProgram(@Param("menuId") Long menuId);

    /** 권한그룹 메뉴 권한(tb_author_menu) + 메뉴·API 연결(tb_menu_prog) 건수. */
    int countMenuReferences(@Param("menuId") Long menuId);

    int deleteMenu(@Param("sysId") Long sysId, @Param("menuId") Long menuId);
}
