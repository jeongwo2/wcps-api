package com.ruda.wcp.module.mywork.workitem.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemSearchRequest;

/** 내 결재·처리함 조회 전용 Mapper (변경은 결재 엔진 ApprovalService 가 한다). */
@Mapper
public interface WorkItemMapper {

    /** 탭 건수: approval(내 순서 대기), request(내가 기안한 진행 중) */
    CamelHashMap selectSummary(@Param("userId") Long userId, @Param("c") WorkItemSearchRequest condition);

    long countWaiting(@Param("userId") Long userId, @Param("c") WorkItemSearchRequest condition);

    List<CamelHashMap> selectWaiting(@Param("userId") Long userId, @Param("c") WorkItemSearchRequest condition);

    long countMine(@Param("userId") Long userId, @Param("c") WorkItemSearchRequest condition);

    List<CamelHashMap> selectMine(@Param("userId") Long userId, @Param("c") WorkItemSearchRequest condition);
}
