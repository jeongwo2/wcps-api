package com.ruda.wcp.module.system.organization.model;

import java.time.LocalDate;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 조직·부서(tb_dept) 등록·수정 파라미터 모델 (조회 결과는 CamelHashMap). 경로·깊이는 Service 가 따로 저장한다. */
@Getter
@Setter
public class Department extends BaseAuditModel {

    private Long deptId;
    private Long parentId;
    private String deptCode;
    private String deptNm;
    private String deptDesc;
    private Integer sortOrdr;
    private String useYn;
    private String deptNmEn;
    private String deptTypeCode;
    private String portalVisibleYn;
    private String approvalAutoYn;
    private LocalDate validFrom;
    private LocalDate validTo;
}
