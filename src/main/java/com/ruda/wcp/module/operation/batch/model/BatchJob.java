package com.ruda.wcp.module.operation.batch.model;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.model.BatchJob
 * 프로그램 목적: 배치 작업(tb_batch_job) 1행
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class BatchJob extends BaseAuditModel {

    private Long jobId;
    private String jobName;
    private String cronExpr;
    private String jobDesc;
    private String useYn;
    private java.time.LocalDateTime lastRunAt;
    private String lastResultCode;
    private java.time.LocalDateTime runRequestedAt;
}
