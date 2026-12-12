package com.ruda.wcp.module.portal.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/** 즐겨찾기(tb_user_favorite) SQL Mapper (SQL: mapper/portal/FavoriteMapper.xml). 모든 쿼리는 user_id 로 본인 데이터만 다룬다. */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface FavoriteMapper {

    /**
     * 메소드명 : selectFavorites
     * 하는 일  : Favorites 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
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
     * 하는 일  : All 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FavoriteService 에서 호출
     * </pre>
     */
    int deleteAll(@Param("userId") Long userId);

    /**
     * 메소드명 : insert
     * 하는 일  : 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param menuId SQL #{menuId} 에 바인딩되는 값
     * @param sortOrdr SQL #{sortOrdr} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] AttendanceService, BannerService, DevDocService 외 5곳 에서 호출
     * </pre>
     */
    int insert(@Param("userId") Long userId, @Param("menuId") Long menuId, @Param("sortOrdr") int sortOrdr,
            @Param("loginId") String loginId);
}
