package com.ruda.wcp.module.system.application.model;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 업무 시스템(tb_sys) 등록·수정 파라미터 모델 (조회 결과는 CamelHashMap). 감사 컬럼은 BaseAuditModel 이 제공한다. */
@Getter
@Setter
public class System extends BaseAuditModel {

    private Long sysId;
    private String sysCode;
    private String sysNm;
    private String sysDesc;
    private String domainUrl;
    private String useYn;
}
