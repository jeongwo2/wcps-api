package com.ruda.wcp.module.system.employee.model;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 사원 인사정보(tb_employee) MyBatis 모델. API 요청·응답에 직접 사용하지 않는다. */
@Getter
@Setter
public class Employee extends BaseAuditModel {

    private Long employeeId;
    private String employeeNo;
    private String employeeCardNo;
    private String employeeNm;
    private Long deptId;
    private String positionCode;
    private String dutyCode;
    private String statusCode;
    private String email;
    private String mobileNo;
    private String extensionNo;
}
