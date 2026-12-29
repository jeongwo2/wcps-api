package com.ruda.wcp.module.master.securitypolicy.dto.request;

import com.ruda.wcp.module.master.securitypolicy.model.SecurityPolicy;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.securitypolicy.dto.request.SecurityPolicyUpdateRequest
 * 프로그램 목적: 보안 정책 수정 요청. 허용 범위는 화면 안내(정책 허용 범위)와 같다
 *  - 업무 설명: 비밀번호 복잡도·사용여부는 이 화면에서 바꾸지 않으므로 받지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class SecurityPolicyUpdateRequest {

    private java.time.LocalDateTime version;

    @jakarta.validation.constraints.Size(min = 5, max = 200)
    private String changeReason;

    @NotNull
    @Min(3)
    @Max(10)
    private Integer maxErrCnt; // 로그인 연속 실패 허용 횟수

    @NotNull
    @Min(5)
    @Max(480)
    private Integer sessionTimeoutMin; // 세션 만료 시간(분)

    @NotNull
    @Min(8)
    @Max(20)
    private Integer passwordMinLength; // 비밀번호 최소 길이

    @NotNull
    @Min(30)
    @Max(180)
    private Integer passwordChangeCycle; // 비밀번호 변경 주기(일)

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public SecurityPolicy toModel() {
        SecurityPolicy policy = new SecurityPolicy();
        policy.setMaxErrCnt(maxErrCnt);
        policy.setSessionTimeoutMin(sessionTimeoutMin);
        policy.setPasswordMinLength(passwordMinLength);
        policy.setPasswordChangeCycle(passwordChangeCycle);
        return policy;
    }
}
