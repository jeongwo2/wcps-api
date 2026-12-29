package com.ruda.wcp.module.master.message.dto.request;

import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.NotBlank;
import com.ruda.wcp.module.master.message.MessagePatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.message.dto.request.MessageSaveRequest
 * 프로그램 목적: 공통메시지 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 *  - 업무 설명: 수정에서는 메시지 코드(업무 키)를 URL 경로로만 받고 본문 값은 무시한다. 영어 문구가 비면 영어 행을 두지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class MessageSaveRequest {

    @Pattern(regexp = MessagePatterns.CODE) // 등록 시 필수, 수정 시 무시 (검증은 Service 에서)
    private String msgCode;

    @NotBlank
    @Pattern(regexp = MessagePatterns.LEVEL)
    private String msgTypeCode;

    @NotBlank
    @Size(max = 200) // 화면 입력 상한 (컬럼은 500)
    private String msgKo;

    @Size(max = 200)
    private String msgEn;

    @Size(max = 200)
    private String msgJa;

    @com.fasterxml.jackson.annotation.JsonIgnore
    @Setter(lombok.AccessLevel.NONE)
    private boolean japaneseSubmitted;

    public void setMsgJa(String msgJa) {
        this.msgJa = msgJa;
        this.japaneseSubmitted = true;
    }

    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isJapaneseSubmitted() {
        return japaneseSubmitted;
    }

    private java.time.LocalDateTime version;

    @NotBlank
    @YesNo
    private String useYn;
}
