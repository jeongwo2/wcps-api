package com.ruda.wcp.module.content.filepolicy.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.filepolicy.model.FilePolicy
 * 프로그램 목적: 파일 업로드 정책(tb_file_policy) 1행. 단일 테이블 CRUD 파라미터 모델
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class FilePolicy extends BaseAuditModel {

    private Long filePolicyId;
    private String policyCode;
    private String policyNm;
    private Long maxFileSizeBytes;
    private Integer maxFileCount;
    private String useYn;
}
