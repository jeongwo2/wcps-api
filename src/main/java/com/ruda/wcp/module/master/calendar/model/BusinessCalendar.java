package com.ruda.wcp.module.master.calendar.model;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.model.BusinessCalendar
 * 프로그램 목적: 공휴일(tb_biz_calendar) 1행
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class BusinessCalendar extends BaseAuditModel {

    private Long calId;
    private String calTypeCode;
    private String calNm;
    private java.time.LocalDate startDate;
    private java.time.LocalDate endDate;
    private String repeatYn;
    private String remark;
}
