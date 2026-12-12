package com.ruda.wcp.module.devportal.doc.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSearchRequest;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.doc.mapper.DevDocMapper
 * 프로그램 목적: 개발 문서 카탈로그(기능·인터페이스·공통 예제·가이드) SQL 연결 (SQL: resources/mapper/devportal/doc/DevDocMapper.xml)
 *  - 사용처    : DevDocService 만 호출한다. 삭제는 행을 지우지 않고 use_yn = 'N' 으로 바꾼다(논리 삭제).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface DevDocMapper {

    /**
     * 메소드명 : count
     * 하는 일  : 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] DevDocService, FaqService 에서 호출
     * </pre>
     */
    long count(@Param("c") DevDocSearchRequest condition);

    /** 목록(유형·정렬순·코드순). */
    List<CamelHashMap> selectList(@Param("c") DevDocSearchRequest condition);

    /** 사용 중인 문서 1건. 없으면 null. */
    CamelHashMap selectOne(@Param("docId") Long docId);

    /** 같은 유형·코드의 문서 건수(수정 시 본인 제외, 등록 시 excludeDocId=0). */
    int countByCode(@Param("type") String type, @Param("code") String code, @Param("excludeDocId") long excludeDocId);

    /** 등록. 키: docTypeCode, docCode, title, summary, content, screenCode, apiPath, sourcePath, sortOrdr, loginId. (관련 테이블은 insertTables) */
    int insert(CamelHashMap values);

    /** 수정(유형·코드 제외). 키: docId + 위 값. 사용 중이 아니면 0. */
    int update(CamelHashMap values);

    /** 문서의 관련 테이블 전체 삭제(수정 시 다시 넣기 전). */
    int deleteTables(@Param("docId") Long docId);

    /** 문서의 관련 테이블 등록. tables 의 순서가 표시 순서(sort_ordr)가 된다. 빈 목록으로 호출하지 않는다. */
    int insertTables(@Param("docId") Long docId, @Param("tables") List<String> tables, @Param("loginId") String loginId);

    /** 논리 삭제. 이미 삭제됐거나 없으면 0. */
    int disable(@Param("docId") Long docId, @Param("loginId") String loginId);
}
