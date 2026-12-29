package com.ruda.wcp.module.devportal.catalog.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

@Mapper
public interface InterfaceSpecMapper {
    List<CamelHashMap> recentRuns(@Param("jobCode") String jobCode, @Param("size") int size);
}
