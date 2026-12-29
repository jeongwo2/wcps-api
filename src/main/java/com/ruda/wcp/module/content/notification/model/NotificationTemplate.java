package com.ruda.wcp.module.content.notification.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.model.NotificationTemplate
 * 프로그램 목적: 알림 템플릿(tb_ntcn_tmpl) 1행. 같은 코드의 언어별 행 중 한국어(ko)만 화면에서 다룬다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class NotificationTemplate extends BaseAuditModel {

    private Long ntcnTmplId;
    private String tmplCode;
    private String tmplNm;
    private String sendTypeCode;
    private String langCode;
    private String subjectTmpl;
    private String tmplCntnt;
    private String useYn;
}
