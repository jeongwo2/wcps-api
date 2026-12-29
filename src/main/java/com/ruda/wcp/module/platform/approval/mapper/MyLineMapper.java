package com.ruda.wcp.module.platform.approval.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/** 개인 결재선 저장 테이블에 접근하는 SQL 인터페이스. */
@Mapper
public interface MyLineMapper {
    Long lockOwner(@Param("userId") long userId);
    List<CamelHashMap> selectItemProxies(@Param("userIds") List<Long> userIds);
    int markUsed(@Param("userId") long userId, @Param("id") long id);
    int countActiveUser(@Param("userId") long userId);
    int countActiveForm(@Param("formId") long formId);
    int clearDefault(@Param("userId") long userId, @Param("id") long id,
            @Param("formId") Long formId, @Param("loginId") String loginId);
    List<CamelHashMap> selectLines(@Param("userId") long userId, @Param("formId") Long formId);
    CamelHashMap selectLine(@Param("userId") long userId, @Param("id") long id);
    List<CamelHashMap> selectItems(@Param("id") long id);
    int insertLine(@Param("userId") long userId, @Param("name") String name, @Param("formId") Long formId,
            @Param("defaultYn") String defaultYn, @Param("loginId") String loginId);
    long selectLastId();
    int updateLine(@Param("userId") long userId, @Param("id") long id, @Param("version") long version,
            @Param("name") String name, @Param("formId") Long formId, @Param("defaultYn") String defaultYn,
            @Param("loginId") String loginId);
    int deleteItems(@Param("id") long id);
    int insertItem(@Param("id") long id, @Param("seq") int seq, @Param("type") String type,
            @Param("userId") long userId, @Param("loginId") String loginId);
    int softDelete(@Param("userId") long userId, @Param("id") long id, @Param("version") long version,
            @Param("loginId") String loginId);
    int updateOrder(@Param("userId") long userId, @Param("id") long id, @Param("version") long version,
            @Param("sortOrder") int sortOrder, @Param("loginId") String loginId);
}
