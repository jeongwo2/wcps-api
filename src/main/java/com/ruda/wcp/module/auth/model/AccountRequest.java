package com.ruda.wcp.module.auth.model;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 로그인 전 계정 관련 요청(tb_auth_request) 조회·등록·처리 모델.
 */
@Getter
@Setter
@ToString(exclude = { "applicantName", "loginId", "departmentName", "email", "mobileNo", "message", "adminComment" })
public class AccountRequest extends BaseAuditModel {
    private Long authRequestId;
    private String requestTypeCode;
    private String applicantName;
    private String loginId;
    private String departmentName;
    private String email;
    private String mobileNo;
    private String message;
    private String statusCode;
    private String adminComment;
    private java.time.LocalDateTime processedAt;
    private String processedBy;
}
