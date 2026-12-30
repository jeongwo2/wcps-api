package com.ruda.wcp.module.adminportal.contentadmin.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.adminportal.contentadmin.dto.ContentDtos;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.contentadmin.mapper.FaqMapper
 * 프로그램 목적: FAQ 관리(관리자)·조회(사용자) SQL 연결 (SQL: resources/mapper/adminportal/contentadmin/FaqMapper.xml)
 *  - 규칙      : 삭제는 use_yn = 'N' 논리 삭제. INSERT·UPDATE 값은 CamelHashMap 1개로 넘긴다.
 *  - 사용처    : FaqService 만 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface FaqMapper {

    /**
     * 메소드명 : count
     * 하는 일  : 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] DevDocService, FaqService 에서 호출
     * </pre>
     */
    long count(@Param("c") ContentDtos.FaqSearch condition);

    /** 목록(분류·정렬순). */
    List<CamelHashMap> selectList(@Param("c") ContentDtos.FaqSearch condition);

    List<CamelHashMap> selectCategories(@Param("keywordPattern") String keywordPattern);

    List<CamelHashMap> selectTop(@Param("size") int size);

    List<CamelHashMap> selectSuggestions(@Param("keywordPattern") String keywordPattern);

    /** 사용 중인 FAQ 1건. 없으면 null. */
    CamelHashMap selectOne(@Param("faqId") Long faqId);

    /** 조회수 1 증가(사용자 상세 조회 시). */
    int increaseViews(@Param("faqId") Long faqId);

    /** 등록. 키: categoryCode, question, answer, sortOrdr, loginId. 생성 PK 는 faqId 키에 채워진다. */
    int insert(CamelHashMap values);

    /** 수정. 키: faqId + 위 값. 사용 중이 아니면 0. */
    int update(CamelHashMap values);

    /** 논리 삭제. 없으면 0. */
    int disable(@Param("faqId") Long faqId, @Param("loginId") String loginId);
}
