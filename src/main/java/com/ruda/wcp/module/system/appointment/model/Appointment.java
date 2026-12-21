package com.ruda.wcp.module.system.appointment.model;

import java.time.LocalDate;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.model.Appointment
 * 프로그램 목적: 발령 1건의 INSERT 파라미터 모델 (tb_user_transfer, 단일 테이블 CRUD 용)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class Appointment extends BaseAuditModel {
    private Long transferId; // INSERT 후 생성 PK
    private String apptNo;
    private Long userId;
    private String transferTypeCode;
    private LocalDate effectiveDate;
    private Long fromDeptId;
    private Long toDeptId;
    private String fromPositionCode;
    private String toPositionCode;
    private String fromDutyCode;
    private String toDutyCode;
    private String mainYn;
    private LocalDate concEndDate;
    private String afterUserStatus;
    private String transferStatusCode;
    private String srcTypeCode;
    private String docNo;
    private String reason;
}
