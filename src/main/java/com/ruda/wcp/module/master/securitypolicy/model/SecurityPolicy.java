package com.ruda.wcp.module.master.securitypolicy.model;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.securitypolicy.model.SecurityPolicy
 * 프로그램 목적: 로그인·보안 정책(tb_sec_policy) 1행. 시스템(WCP)당 1건
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class SecurityPolicy extends BaseAuditModel {

    private Long policyId;
    private Integer passwordChangeCycle;
    private Integer maxErrCnt;
    private Integer sessionTimeoutMin;
    private Integer passwordMinLength;
    private String passwordComplexityCode;
    private String useYn;
}
