package com.ruda.wcp.module.devportal.log.mapper;

import com.ruda.wcp.module.devportal.log.dto.DevLogQuery;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;

@Mapper
public interface DevLogMapper {
    List<CamelHashMap> page(@Param("c") DevLogQuery query);
    List<CamelHashMap> summary(@Param("c") DevLogQuery query);
    List<CamelHashMap> trace(@Param("trace") String trace, @Param("since") LocalDateTime since);
    CamelHashMap detail(@Param("kind") String kind, @Param("id") long id);
}
