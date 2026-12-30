package com.ruda.wcp.module.devportal.support.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.support.mapper.DeveloperAccessMapper
 * 프로그램 목적: 개발자 포털 접근 가능 여부(개발자·최고관리자 권한 보유)를 세는 SQL 연결
 *               (SQL: resources/mapper/devportal/support/DeveloperAccessMapper.xml)
 *  - 사용처    : DeveloperChecker 만 호출한다. 업무 Service 는 DeveloperChecker 를 사용한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface DeveloperAccessMapper {

    List<String> selectGrantedMenus(@Param("loginId") String loginId);

    /** 사용 중인 사용자에게 지정한 코드의 사용 중인 권한그룹(시스템 WCP 소속)이 유효기간 안에 부여된 건수. */
    int countRoleAssignments(@Param("loginId") String loginId, @Param("roleCodes") List<String> roleCodes);
}
