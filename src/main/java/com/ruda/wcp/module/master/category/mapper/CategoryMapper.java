package com.ruda.wcp.module.master.category.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.master.category.model.Category;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.category.mapper.CategoryMapper
 * 프로그램 목적: 분류체계 SQL 연결 (SQL: resources/mapper/master/category/CategoryMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface CategoryMapper {

    /**
     * 메소드명 : selectCategoryList
     * 하는 일  : Category 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @return 조회 목록
     * <pre>
     *  [사용처] CategoryService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectCategoryList();

    /**
     * 메소드명 : selectCategorySummary
     * 하는 일  : Category Summary 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param categoryId SQL #{categoryId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] CategoryService 에서 호출
     * </pre>
     */
    CamelHashMap selectCategorySummary(@Param("categoryId") Long categoryId);

    /**
     * 메소드명 : selectCategoryByCode
     * 하는 일  : Category By Code 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param categoryCode SQL #{categoryCode} 에 바인딩되는 값
     * @return Category
     * <pre>
     *  [사용처] CategoryService 에서 호출
     * </pre>
     */
    Category selectCategoryByCode(@Param("categoryCode") String categoryCode);

    /**
     * 메소드명 : selectCategory
     * 하는 일  : Category 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param categoryId SQL #{categoryId} 에 바인딩되는 값
     * @return Category
     * <pre>
     *  [사용처] CategoryService 에서 호출
     * </pre>
     */
    Category selectCategory(@Param("categoryId") Long categoryId);

    /**
     * 메소드명 : countChildren
     * 하는 일  : Children 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param categoryId SQL #{categoryId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] CategoryService, PositionService 에서 호출
     * </pre>
     */
    int countChildren(@Param("categoryId") Long categoryId);

    /**
     * 메소드명 : insertCategory
     * 하는 일  : Category 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param category SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] CategoryService 에서 호출
     * </pre>
     */
    int insertCategory(Category category);

    /**
     * 메소드명 : updateCategory
     * 하는 일  : Category 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param category SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] CategoryService 에서 호출
     * </pre>
     */
    int updateCategory(Category category);

    /**
     * 메소드명 : deleteCategory
     * 하는 일  : Category 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param categoryId SQL #{categoryId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] CategoryService 에서 호출
     * </pre>
     */
    int deleteCategory(@Param("categoryId") Long categoryId);
}
