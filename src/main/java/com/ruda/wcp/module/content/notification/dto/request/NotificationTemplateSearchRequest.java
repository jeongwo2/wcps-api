package com.ruda.wcp.module.content.notification.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import com.ruda.wcp.module.content.notification.NotificationPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.dto.request.NotificationTemplateSearchRequest
 * 프로그램 목적: 알림 템플릿 목록 검색 조건. 정렬은 템플릿 코드 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class NotificationTemplateSearchRequest extends PageCondition {

    @Size(max = 30)
    private String tmplCode;

    @Size(max = 100)
    private String tmplNm;

    @Pattern(regexp = NotificationPatterns.CHANNEL)
    private String sendTypeCode;
}
