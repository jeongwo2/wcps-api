package com.ruda.wcp.module.mywork.leave.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 휴가 신청(tb_leave_request) 매핑 모델. applicantName 은 조회 시 사용자 테이블에서 조인해 채운다(저장 대상 아님). */
@Getter
@Setter
public class LeaveRequest extends BaseAuditModel {
    private Long leaveReqId;
    private Long userId;
    private String applicantName;
    /** ANNUAL / HALF_AM / HALF_PM */
    private String leaveTypeCode;
    private LocalDate startDate;
    private LocalDate endDate;
    private BigDecimal leaveDays;
    private String reason;
    /** REQUESTED / APPROVED / REJECTED / CANCELED */
    private String statusCode;
    private String decidedBy;
    private LocalDateTime decidedAt;
    private String decisionComment;
    private LocalDateTime createdAt;
}
