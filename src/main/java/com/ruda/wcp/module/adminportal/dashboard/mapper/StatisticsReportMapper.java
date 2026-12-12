package com.ruda.wcp.module.adminportal.dashboard.mapper;

import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;

@Mapper
public interface StatisticsReportMapper {
    List<CamelHashMap> daily(@Param("from") LocalDate from, @Param("to") LocalDate to, @Param("departmentId") Long departmentId);
    List<CamelHashMap> departments(@Param("from") LocalDate from, @Param("to") LocalDate to);
    List<CamelHashMap> holidays();
}
