package com.ruda.wcp.global.security;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.AdminAccessMapper
 * 프로그램 목적: 최고관리자(SYS_ADMIN) 권한 보유 여부를 세는 SQL 연결 (SQL: resources/mapper/global/security/AdminAccessMapper.xml)
 *  - 업무 설명: tb_user(사용 중) → tb_user_author → tb_author_grp(사용 중, 시스템 WCP, 코드 SYS_ADMIN) 를 조인해 건수를 반환한다.
 *  - 책임      : 관리자 판단용 조회 1건
 *  - 허용 의존 : 없음 (MyBatis Mapper)
 *  - 사용처    : AdministratorChecker 만 호출한다. 업무 Service 는 이 Mapper 대신 AdministratorChecker 를 사용한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록 (XML namespace 와 연결)
public interface AdminAccessMapper {
    Long sessionVersion(@org.apache.ibatis.annotations.Param("loginId") String loginId);

    /**
     * 사용 중인 사용자에게 사용 중인 SYS_ADMIN 권한그룹이 할당된 건수.
     * @param loginId 로그인 ID (#{loginId} 바인딩)
     * @return 0 이면 관리자 아님
     */
    int countAdminAssignments(@Param("loginId") String loginId);
}
