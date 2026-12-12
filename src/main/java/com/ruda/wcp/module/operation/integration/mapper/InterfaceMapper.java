package com.ruda.wcp.module.operation.integration.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.operation.integration.dto.InterfaceDtos.Search;

/** 연계 관제 SQL. 검색·작업 상태 검증은 Service, 원자적 상태 변경은 조건부 UPDATE가 맡는다. */
@Mapper
public interface InterfaceMapper {
    List<CamelHashMap> sources();
    CamelHashMap lockSource(@Param("code") String code);
    long count(Search search);
    List<CamelHashMap> runs(Search search);
    CamelHashMap run(@Param("id") long id);
    List<CamelHashMap> records(@Param("id") long id);
    List<CamelHashMap> attempts(@Param("id") long id);
    List<CamelHashMap> lockRuns(@Param("ids") List<Long> ids);
    List<Long> parentRuns(@Param("ids") List<Long> ids);
    List<CamelHashMap> lockRecords(@Param("runIds") List<Long> runIds, @Param("recordIds") List<Long> recordIds);
    CamelHashMap request(@Param("id") String id);
    void insertRequest(@Param("id") String id, @Param("actor") String actor, @Param("spec") String spec, @Param("accepted") int accepted);
    int pendingSource(@Param("code") String code);
    int reserve(@Param("id") long id);
    void command(@Param("id") String id, @Param("requestId") String requestId, @Param("code") String code,
            @Param("recordId") Long recordId, @Param("type") String type, @Param("actor") String actor);
    void markRun(@Param("id") long id);
}
