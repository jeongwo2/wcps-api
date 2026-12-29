/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.UserScopeMapper
 * 프로그램 목적: 사용자의 소속 부서와 권한그룹을 조회한다. SQL 은 mapper/global/security/UserScopeMapper.xml.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 소속 부서 2) 부서 상하 관계 3) 권한그룹
 * 코딩 순서 : XML 쿼리 → 이 인터페이스 → UserScopeResolver
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
package com.ruda.wcp.global.security;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

@Mapper // XML 의 쿼리와 메서드 이름이 같으면 자동 연결
public interface UserScopeMapper {

    /** 원소속 + 오늘 유효한 겸직 부서 ID */
    List<Long> selectDeptIds(@Param("userId") Long userId);

    /** 사용 중인 부서의 (deptId, parentId) 전체 */
    List<CamelHashMap> selectDeptTree();

    /** 오늘 유효한 권한그룹 ID (개인 + 사용자 그룹 + 기본 GEN_USER) */
    List<Long> selectAuthorGrpIds(@Param("userId") Long userId);
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 읽기 전용 3개 쿼리. 데이터 흐름: userId → SQL → 목록.
 * - 개선점: TODO:[개선안] 부서 트리는 자주 바뀌지 않으므로 캐시 후보.
 *
 * [초보자 핵심 개념]
 * 1) @Mapper : 인터페이스만 만들면 MyBatis 가 구현체를 만들어 준다.
 * 2) @Param : XML 의 #{이름} 과 연결되는 파라미터 이름.
 * ============================================================================
 */
