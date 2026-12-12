package com.ruda.wcp.module.support.inquiry.dto.response;

import java.time.LocalDateTime;
import com.ruda.wcp.module.support.inquiry.model.Inquiry;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.dto.response.InquiryDetailResponse
 * 프로그램 목적: 본인 문의 상세와 공개 답변만 전달한다.
 * 주요 기능: 상세·버전·답변 변환 / 코딩 순서: 소유권 확인 → 모델 → DTO
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
public record InquiryDetailResponse(Long inquiryId, String typeCode, String title, String statusCode,
        LocalDateTime createdAt, LocalDateTime updatedAt, String body, String relatedScreenCode,
        LocalDateTime version, Answer answer) {

    public record Answer(String body, LocalDateTime answeredAt) {
    }

    /** 메소드명: from / 하는 일: 미답변은 null, 내부 필드는 제외 / @param value 소유 확인한 문의 / @return 상세 DTO */
    public static InquiryDetailResponse from(Inquiry value) {
        Answer answer = value.getAnswerBody() == null ? null : new Answer(value.getAnswerBody(), value.getAnsweredAt());
        return new InquiryDetailResponse(value.getInquiryId(), value.getTypeCode(), value.getTitle(), value.getStatusCode(),
                value.getCreatedAt(), value.getUpdatedAt(), value.getBody(), value.getRelatedScreenCode(), value.getUpdatedAt(), answer);
    }
}

/* [코드 리뷰] 답변 등록 기능은 후속 범위이며 조회만 제공한다.
 * [초보자 핵심 개념] 중첩 record는 응답의 하위 구조다. version은 다음 변경의 비교값이다. */
