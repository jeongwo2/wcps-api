package com.ruda.wcp.module.support.inquiry.dto.request;

import com.ruda.wcp.module.support.inquiry.model.Inquiry;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.dto.request.InquiryBaseRequest
 * 프로그램 목적: 등록·수정 공통 항목과 검증을 한 곳에 선언한다.
 * 주요 기능: 유형·텍스트·관련 화면 검증 / 코딩 순서: 공백 제거 → Bean Validation → 모델 변환
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
@Getter
@Setter
public class InquiryBaseRequest {
    @NotBlank
    @Pattern(regexp = "^(QUESTION|ERROR|IMPROVEMENT)$")
    private String typeCode;

    @NotBlank
    @Size(max = 100)
    private String title;

    @NotBlank
    @Size(max = 2000)
    private String body;

    @Size(max = 20)
    @Pattern(regexp = "^(|[A-Z][A-Z0-9_]{0,19})$")
    private String relatedScreenCode;

    /** 메소드명: setTitle / 하는 일: 검증 전에 양끝 공백 제거 / @param title 문의 제목 */
    public void setTitle(String title) {
        this.title = title == null ? null : title.trim();
    }

    /** 메소드명: setBody / 하는 일: 일반 텍스트 양끝 공백 제거 / @param body 문의 본문 */
    public void setBody(String body) {
        this.body = body == null ? null : body.trim();
    }

    /** 메소드명: toModel / 하는 일: 사용자 수정 허용 필드만 변환 / @return 저장 모델 */
    public Inquiry toModel() {
        Inquiry inquiry = new Inquiry();
        inquiry.setTypeCode(typeCode);
        inquiry.setTitle(title);
        inquiry.setBody(body);
        inquiry.setRelatedScreenCode(relatedScreenCode == null || relatedScreenCode.isEmpty() ? null : relatedScreenCode);
        return inquiry;
    }
}

/* [코드 리뷰] 상태·소유자·답변·감사는 요청에 선언하지 않는다. 관련 화면은 실제 메뉴 코드 VARCHAR(20)에 맞춘다.
 * [초보자 핵심 개념] NotBlank는 공백뿐인 값을 거부한다. 텍스트는 HTML로 실행하지 않는다. */
