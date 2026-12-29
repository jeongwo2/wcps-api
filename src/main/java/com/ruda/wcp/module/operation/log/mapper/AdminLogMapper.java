package com.ruda.wcp.module.operation.log.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.operation.log.dto.request.AdminLogSearch;

@Mapper
public interface AdminLogMapper {
    record Filter(String kind, AdminLogSearch search, LocalDateTime from, LocalDateTime to,
            int limit, long offset) {}

    long count(Filter filter);
    List<CamelHashMap> list(Filter filter);
    List<CamelHashMap> summary(Filter filter);
    CamelHashMap detail(@Param("kind") String kind, @Param("id") long id);
    List<CamelHashMap> trace(@Param("traceId") String traceId);
    List<CamelHashMap> actions(@Param("id") long id);
    List<String> targets();
    List<CamelHashMap> loginFailures(@Param("filter") Filter filter, @Param("byIp") boolean byIp);
}
