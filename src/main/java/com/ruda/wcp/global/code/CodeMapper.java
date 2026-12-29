package com.ruda.wcp.global.code;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.ruda.wcp.global.util.CamelHashMap;

/** 사용 중인 공통코드 전체 조회 SQL 연결 (SQL: resources/mapper/global/code/CodeMapper.xml). 업무 Service 는 이 Mapper 대신 CodeProvider 를 사용한다. */
@Mapper // MyBatis Mapper 인터페이스 등록 (XML namespace 와 연결)
public interface CodeMapper {
    /** 사용 중인 그룹의 사용 중·유효기간 내 코드 전체 (그룹 코드, 정렬 순서, 코드값 순). */
    List<CamelHashMap> selectActiveCodes();
}
