package com.ruda.wcp.module.devportal.catalog.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.ruda.wcp.global.util.CamelHashMap;

/** 권한 관리 프로그램과 API 경로의 연결을 읽는다. */
@Mapper
public interface ApiSpecMapper {
    List<CamelHashMap> selectRoutes();
}
