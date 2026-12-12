package com.ruda.wcp.module.content.notification.dto.request;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.content.notification.model.NotificationTemplate;

import jakarta.validation.constraints.NotBlank;
import com.ruda.wcp.module.content.notification.NotificationPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.dto.request.NotificationTemplateSaveRequest
 * 프로그램 목적: 알림 템플릿 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class NotificationTemplateSaveRequest {

    public static final String LANG_KO = "ko";

    @UpperSnakeCode // 등록 시 필수, 수정에서는 URL 경로의 PK 로 대상을 정하므로 값을 무시한다
    @Size(max = 30)
    private String tmplCode;

    @NotBlank
    @Size(max = 100)
    private String tmplNm;

    @NotBlank
    @Pattern(regexp = NotificationPatterns.CHANNEL)
    private String sendTypeCode;

    @NotBlank
    @Size(max = 100) // 화면 입력 상한 (컬럼은 255)
    private String subjectTmpl;

    @NotBlank
    @Size(max = 2000)
    private String tmplCntnt;

    @NotBlank
    @YesNo
    private String useYn;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param ntcnTmplId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public NotificationTemplate toModel(Long ntcnTmplId) {
        NotificationTemplate template = new NotificationTemplate();
        template.setNtcnTmplId(ntcnTmplId);
        template.setTmplCode(tmplCode);
        template.setTmplNm(tmplNm);
        template.setSendTypeCode(sendTypeCode);
        template.setLangCode(LANG_KO);
        template.setSubjectTmpl(subjectTmpl);
        template.setTmplCntnt(tmplCntnt);
        template.setUseYn(useYn);
        return template;
    }
}
