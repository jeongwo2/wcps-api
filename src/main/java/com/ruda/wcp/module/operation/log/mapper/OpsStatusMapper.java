package com.ruda.wcp.module.operation.log.mapper;

import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.operation.log.dto.response.OpsStatusResponse.Action;

/** 운영 관제 조회와 버전 조건부 조치 저장. SQL 값은 모두 바인딩한다. */
@Mapper
public interface OpsStatusMapper {
    CamelHashMap summary(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
    List<CamelHashMap> hours(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
    List<CamelHashMap> channels(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
    List<CamelHashMap> batches(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
    CamelHashMap detail(@Param("id") long id);
    List<CamelHashMap> recent();
    int save(@Param("id") long id, @Param("action") Action action, @Param("actor") String actor);
    void audit(@Param("id") long id, @Param("action") Action action, @Param("actor") String actor);
}
