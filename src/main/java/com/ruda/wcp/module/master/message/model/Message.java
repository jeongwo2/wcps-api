package com.ruda.wcp.module.master.message.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.message.model.Message
 * 프로그램 목적: 공통메시지(tb_cmmn_msg) 1행. 같은 메시지 코드의 언어(ko/en)별 문구가 각각 한 행이다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class Message extends BaseAuditModel {

    private Long cmmnMsgId;
    private String msgCode;
    private String langCode;
    private String msgCntnt;
    private String msgTypeCode;
    private String useYn;
}
