package com.ruda.wcp.module.portal.favorite.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/** 즐겨찾기 SQL Mapper. 저장 데이터는 user_id 로 제한하고, 메뉴 유효성은 WCP 메뉴에서 확인한다. */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface FavoriteMapper {

    /**
     * 메소드명 : selectFavorites
     * 하는 일  : 로그인 사용자가 저장한 메뉴를 표시 순서대로 조회한다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] FavoriteService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectFavorites(@Param("userId") Long userId);

    /** 즐겨찾기로 쓸 수 있는 메뉴(사용 중·화면 URL 있음·WCP 소속) 개수. */
    int countAvailableMenus(@Param("menuIds") List<Long> menuIds);

    /**
     * 메소드명 : deleteAll
     * 하는 일  : 새 목록을 저장하기 전에 해당 사용자의 기존 즐겨찾기를 지운다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FavoriteService 에서 호출
     * </pre>
     */
    int deleteAll(@Param("userId") Long userId);

    /**
     * 메소드명 : insert
     * 하는 일  : 메뉴 ID 와 화면 표시 순서를 사용자 즐겨찾기로 저장한다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param menuId SQL #{menuId} 에 바인딩되는 값
     * @param sortOrdr SQL #{sortOrdr} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FavoriteService.replace
     * </pre>
     */
    int insert(@Param("userId") Long userId, @Param("menuId") Long menuId, @Param("sortOrdr") int sortOrdr,
            @Param("loginId") String loginId);
}
