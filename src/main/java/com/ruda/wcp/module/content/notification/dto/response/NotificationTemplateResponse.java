package com.ruda.wcp.module.content.notification.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.module.content.notification.model.NotificationTemplate;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.dto.response.NotificationTemplateResponse
 * 프로그램 목적: 알림 템플릿 1건 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record NotificationTemplateResponse(
        Long ntcnTmplId,
        String tmplCode,
        String tmplNm,
        String sendTypeCode,
        String subjectTmpl,
        String tmplCntnt,
        String useYn,
        LocalDateTime updatedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(NotificationTemplateResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param template 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static NotificationTemplateResponse from(NotificationTemplate template) {
        return new NotificationTemplateResponse(template.getNtcnTmplId(), template.getTmplCode(), template.getTmplNm(),
                template.getSendTypeCode(), template.getSubjectTmpl(), template.getTmplCntnt(), template.getUseYn(),
                template.getUpdatedAt());
    }
}
