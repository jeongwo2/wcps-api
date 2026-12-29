package com.ruda.wcp.module.devportal.doc.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: FunctionSpecMapper.java
 * 프로그램 목적: 화면 프로그램과 기능 명세 연결을 조회한다.
 * 변경이력: 2026.12.28 추적표 전용 API·테이블 연결 집계 추가
 * ============================================================================
 */
@Mapper // XML namespace의 쿼리를 인터페이스 메서드에 연결한다.
public interface FunctionSpecMapper {
    List<CamelHashMap> selectFunctions(@Param("q") String keywordPattern, @Param("biz") String businessModule,
            @Param("includeInactive") boolean includeInactive, @Param("limit") int limit, @Param("offset") long offset);

    long countFunctions(@Param("q") String keywordPattern, @Param("biz") String businessModule,
            @Param("includeInactive") boolean includeInactive);

    /** 내보내기 대상 화면과 연결 건수를 제한된 행으로 한 번에 조회한다. */
    List<CamelHashMap> selectTraceRows(@Param("q") String keywordPattern, @Param("biz") String businessModule,
            @Param("includeInactive") boolean includeInactive, @Param("includeNone") boolean includeNone, @Param("limit") int limit);

    CamelHashMap selectFunction(@Param("id") Long id);

    List<CamelHashMap> selectTableUsages(@Param("name") String name);

    List<String> selectTables(@Param("docId") Long docId);
}

/*
 * [코드 리뷰] 화면 목록, 화면별 연결 정보, 추적표 조회가 화면 프로그램 식별자를 기준으로 동작한다.
 * [핵심 개념] 1) @Param은 XML 바인딩 이름을 선언한다. 2) 최대 조회 수는 서비스에서 정한다.
 */
