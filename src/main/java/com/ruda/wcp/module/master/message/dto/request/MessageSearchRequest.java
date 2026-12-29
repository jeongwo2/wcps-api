package com.ruda.wcp.module.master.message.dto.request;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import com.ruda.wcp.module.master.message.MessagePatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.message.dto.request.MessageSearchRequest
 * 프로그램 목적: 공통메시지 목록 검색 조건. 정렬은 메시지 코드 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class MessageSearchRequest extends PageCondition {

    @Size(max = 50)
    private String msgCode; // 메시지 코드 부분 일치

    @Size(max = 100)
    private String text; // 한국어·영어 문구 부분 일치

    @Pattern(regexp = MessagePatterns.LEVEL)
    private String msgTypeCode;

    @YesNo
    private String useYn;

    @YesNo
    private String untranslatedYn;

    public void setKeyword(String keyword) { this.text = keyword; }
    public void setMessage_type(String type) { this.msgTypeCode = type; }
    public void setUse_yn(String useYn) { this.useYn = useYn; }
    public void setUntranslated_yn(String untranslatedYn) { this.untranslatedYn = untranslatedYn; }
}
