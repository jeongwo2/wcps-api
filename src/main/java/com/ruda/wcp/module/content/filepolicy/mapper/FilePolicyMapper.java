package com.ruda.wcp.module.content.filepolicy.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.filepolicy.dto.request.FilePolicySearchRequest;
import com.ruda.wcp.module.content.filepolicy.model.FilePolicy;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.filepolicy.mapper.FilePolicyMapper
 * 프로그램 목적: 파일 정책 SQL 연결 (SQL: resources/mapper/content/filepolicy/FilePolicyMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface FilePolicyMapper {

    /**
     * 메소드명 : selectPolicyList
     * 하는 일  : Policy 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] FilePolicyService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectPolicyList(FilePolicySearchRequest condition);

    /**
     * 메소드명 : countPolicyList
     * 하는 일  : Policy 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] FilePolicyService 에서 호출
     * </pre>
     */
    long countPolicyList(FilePolicySearchRequest condition);

    /**
     * 메소드명 : selectPolicySummary
     * 하는 일  : Policy Summary 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param filePolicyId SQL #{filePolicyId} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] FilePolicyService 에서 호출
     * </pre>
     */
    CamelHashMap selectPolicySummary(@Param("filePolicyId") Long filePolicyId);

    /**
     * 메소드명 : countPolicyByCode
     * 하는 일  : Policy By Code 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param policyCode SQL #{policyCode} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FilePolicyService 에서 호출
     * </pre>
     */
    int countPolicyByCode(@Param("policyCode") String policyCode);

    /**
     * 메소드명 : insertPolicy
     * 하는 일  : Policy 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param policy SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FilePolicyService 에서 호출
     * </pre>
     */
    int insertPolicy(FilePolicy policy);

    /**
     * 메소드명 : updatePolicy
     * 하는 일  : Policy 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param policy SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FilePolicyService, SecurityPolicyService 에서 호출
     * </pre>
     */
    int updatePolicy(FilePolicy policy);

    /**
     * 메소드명 : deletePolicy
     * 하는 일  : Policy 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param filePolicyId SQL #{filePolicyId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FilePolicyService 에서 호출
     * </pre>
     */
    int deletePolicy(@Param("filePolicyId") Long filePolicyId);

    /**
     * 메소드명 : deleteExtensions
     * 하는 일  : Extensions 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param filePolicyId SQL #{filePolicyId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FilePolicyService 에서 호출
     * </pre>
     */
    int deleteExtensions(@Param("filePolicyId") Long filePolicyId);

    /**
     * 메소드명 : insertExtensions
     * 하는 일  : Extensions 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param filePolicyId SQL #{filePolicyId} 에 바인딩되는 값
     * @param extensions SQL #{extensions} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] FilePolicyService 에서 호출
     * </pre>
     */
    int insertExtensions(@Param("filePolicyId") Long filePolicyId, @Param("extensions") List<String> extensions,
            @Param("loginId") String loginId);
}
