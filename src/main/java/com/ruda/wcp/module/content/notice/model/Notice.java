package com.ruda.wcp.module.content.notice.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.model.Notice
 * 프로그램 목적: 공지사항(tb_notice) 1행
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class Notice extends BaseAuditModel {

    private Long noticeId;
    private String categoryNm;
    private String noticeTitle;
    private String noticeCntnt;
    private String pinYn;
    private String noticeStatusCode;
    private Integer viewCnt;
}
