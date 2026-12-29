package com.ruda.wcp.module.master.securitypolicy.mapper;

import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.master.securitypolicy.model.SecurityPolicy;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.securitypolicy.mapper.SecurityPolicyMapper
 * 프로그램 목적: 보안 정책 SQL 연결 (SQL: resources/mapper/master/securitypolicy/SecurityPolicyMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface SecurityPolicyMapper {

    /**
     * 메소드명 : selectPolicy
     * 하는 일  : Policy 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] SecurityPolicyService 에서 호출
     * </pre>
     */
    Optional<SecurityPolicy> selectPolicy(@Param("sysId") Long sysId, @Param("lock") boolean lock);

    /**
     * 메소드명 : updatePolicy
     * 하는 일  : Policy 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param policy SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FilePolicyService, SecurityPolicyService 에서 호출
     * </pre>
     */
    int updatePolicy(SecurityPolicy policy);

    /** 영향 미리보기용 사용자 수 집계(조회 전용). */
    com.ruda.wcp.global.util.CamelHashMap selectImpactCounts(@Param("maxErrCnt") int maxErrCnt);
}
