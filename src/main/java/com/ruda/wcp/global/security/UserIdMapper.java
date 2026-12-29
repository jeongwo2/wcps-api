package com.ruda.wcp.global.security;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 로그인 ID → 사용자 PK 조회 SQL 연결 (SQL: resources/mapper/global/security/UserIdMapper.xml). 업무 Service 는 이 Mapper 대신 UserIdResolver 를 사용한다. */
@Mapper // MyBatis Mapper 인터페이스 등록 (XML namespace 와 연결)
public interface UserIdMapper {
    /** 사용 중인 사용자의 PK. 계정이 없거나 사용 중지면 빈 값. */
    Optional<Long> selectUserIdByLoginId(@Param("loginId") String loginId);
}
