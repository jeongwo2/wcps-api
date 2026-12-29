package com.ruda.wcp.module.master.sysconfig.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.sysconfig.model.SysConfig
 * 프로그램 목적: 시스템 환경설정(tb_sys_config) 1행. 단일 테이블 CRUD 파라미터·조회 결과 모델
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class SysConfig extends BaseAuditModel {

    private Long configId;
    private Long sysId;
    private String configKey;
    private String configVal;
    private String valueTypeCode;
    private String secretYn;
    private String configDesc;
    private String useYn;
}
