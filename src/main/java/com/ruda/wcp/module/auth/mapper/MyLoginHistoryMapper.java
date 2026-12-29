package com.ruda.wcp.module.auth.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/** 본인 접속 이력만 조회한다. */
@Mapper
public interface MyLoginHistoryMapper {
    List<CamelHashMap> selectCounts(@Param("userId") Long userId,
            @Param("fromAt") LocalDateTime fromAt, @Param("toExclusive") LocalDateTime toExclusive);

    long countRows(@Param("userId") Long userId, @Param("fromAt") LocalDateTime fromAt,
            @Param("toExclusive") LocalDateTime toExclusive, @Param("result") String result);

    List<CamelHashMap> selectRows(@Param("userId") Long userId, @Param("fromAt") LocalDateTime fromAt,
            @Param("toExclusive") LocalDateTime toExclusive, @Param("result") String result,
            @Param("size") int size, @Param("offset") long offset);
}
