package com.ruda.wcp.module.operation.check.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.operation.check.dto.request.OpsCheckSearchRequest;
import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.check.mapper.OpsCheckMapper
 * 프로그램 목적: 점검 항목·정합성 점검 SQL 연결 (SQL: resources/mapper/operation/check/OpsCheckMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface OpsCheckMapper {

    /**
     * 메소드명 : selectCheckList
     * 하는 일  : Check 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] OpsCheckService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectCheckList(OpsCheckSearchRequest condition);

    /**
     * 메소드명 : countCheckList
     * 하는 일  : Check 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] OpsCheckService 에서 호출
     * </pre>
     */
    long countCheckList(OpsCheckSearchRequest condition);

    /**
     * 메소드명 : selectCheck
     * 하는 일  : Check 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param checkId SQL #{checkId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] OpsCheckService 에서 호출
     * </pre>
     */
    Optional<CamelHashMap> selectCheck(@Param("checkId") Long checkId);

    /**
     * 메소드명 : saveCheckResult
     * 하는 일  : Check Result 저장 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param checkId SQL #{checkId} 에 바인딩되는 값
     * @param resultCode SQL #{resultCode} 에 바인딩되는 값
     * @param detail SQL #{detail} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] OpsCheckService 에서 호출
     * </pre>
     */
    int saveCheckResult(@Param("checkId") Long checkId, @Param("resultCode") String resultCode, @Param("detail") String detail,
            @Param("updatedBy") String updatedBy);

    int requestRun(@Param("checkId") Long checkId, @Param("updatedBy") String updatedBy);

    /** 정합성 점검 1: 존재하지 않는 부서를 가리키는 사용자 수 */
    long countUsersWithMissingDept();

    /** 정합성 점검 1: 소속 부서가 없는 사용자 수 */
    long countUsersWithoutDept();

    /** 정합성 점검 2: 어느 권한그룹에도 허용되지 않은 사용 중 메뉴 수 */
    long countMenusWithoutPermission();

    /** 정합성 점검 3: 소속 그룹이 없는 공통코드 수 */
    long countCodesWithoutGroup();

    /** 정합성 점검 3: 미사용 그룹에 속한 사용 중 공통코드 수 */
    long countActiveCodesInInactiveGroup();
}
