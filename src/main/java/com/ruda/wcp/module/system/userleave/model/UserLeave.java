package com.ruda.wcp.module.system.userleave.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.model.UserLeave
 * 프로그램 목적: 휴직·복직·퇴사 신청(tb_user_leave) 1행
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class UserLeave extends BaseAuditModel {

    private Long leaveId;
    private Long userId;
    private String leaveTypeCode;
    private String reasonCode;
    private String reasonDetail;
    private LocalDate startDate;
    private LocalDate endDate;
    private String statusCode;
    private LocalDateTime decidedAt;
    private String decidedBy;
}
