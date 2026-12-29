package com.ruda.wcp.module.platform.approval.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 결재 문서 테이블(tb_aprv_doc) 매핑 모델. version 은 낙관적 잠금용, resourceType/resourceId 는 원문 업무 연결 키. */
@Getter
@Setter
public class ApprovalDocument extends BaseAuditModel {
    private Long aprvDocId;
    private String aprvTypeCode;
    private String resourceType;
    private String resourceId;
    private String title;
    private String content;
    private String urgentYn;
    private String statusCode;
    private Long drafterId;
    private String drafterName;
    private Long version;
    private String formCode; // 결재 양식 코드(tb_aprv_form.form_code)
    private String formDataJson; // 양식별 입력값 JSON(휴가일수·금액 등)
    private String docNo; // 공식 문서번호(최종 승인 시 채번)
    private Long draftDeptId;
    private Long fileGrpId;
    private Integer currStepNo; // 현재 결재 대기 순번
    private Integer totStepCnt; // 전체 결재 단계 수(참조 제외)
}
