package com.ruda.wcp.module.master.securitypolicy.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.module.master.securitypolicy.model.SecurityPolicy;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyResponse
 * 프로그램 목적: 보안 정책 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record SecurityPolicyResponse(
        Long policyId,
        Integer maxErrCnt,
        Integer sessionTimeoutMin,
        Integer passwordMinLength,
        Integer passwordChangeCycle,
        String passwordComplexityCode,
        String updatedBy,
        LocalDateTime updatedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(SecurityPolicyResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param policy 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static SecurityPolicyResponse from(SecurityPolicy policy) {
        return new SecurityPolicyResponse(policy.getPolicyId(), policy.getMaxErrCnt(), policy.getSessionTimeoutMin(),
                policy.getPasswordMinLength(), policy.getPasswordChangeCycle(), policy.getPasswordComplexityCode(),
                policy.getUpdatedBy(), policy.getUpdatedAt());
    }
}
