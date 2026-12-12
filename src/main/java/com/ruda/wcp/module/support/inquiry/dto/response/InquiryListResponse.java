package com.ruda.wcp.module.support.inquiry.dto.response;

import java.time.LocalDateTime;
import com.ruda.wcp.module.support.inquiry.model.Inquiry;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.dto.response.InquiryListResponse
 * 프로그램 목적: 문의 목록에서 본문·내부 담당자 정보를 제외한다.
 * 주요 기능: 목록 필드 변환 / 코딩 순서: 모델 → DTO → JSON
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
public record InquiryListResponse(Long inquiryId, String typeCode, String title, String statusCode,
                                  LocalDateTime createdAt, LocalDateTime updatedAt) {
    /** 메소드명: from / 하는 일: 허용된 목록 필드 변환 / @param value DB 문의 / @return 목록 DTO */
    public static InquiryListResponse from(Inquiry value) {
        return new InquiryListResponse(value.getInquiryId(), value.getTypeCode(), value.getTitle(),
                value.getStatusCode(), value.getCreatedAt(), value.getUpdatedAt());
    }
}

/* [코드 리뷰] 소유자 ID와 감사 수행자는 응답하지 않는다.
 * [초보자 핵심 개념] DTO는 외부 계약이다. record는 변경 불가능한 값이다. */
