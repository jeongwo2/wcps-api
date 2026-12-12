package com.ruda.wcp.module.support.inquiry.dto.request;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.dto.request.InquiryUpdateRequest
 * 프로그램 목적: 문의 수정 입력과 필수 version을 받는다.
 * 주요 기능: 공통 필드 검증·버전 / 코딩 순서: 바인딩 → 검증 → Service
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
@Getter
@Setter
public class InquiryUpdateRequest extends InquiryBaseRequest {
    @NotNull
    private LocalDateTime version;
}

/* [코드 리뷰] version은 상세의 updated_at 값이다.
 * [초보자 핵심 개념] 낙관적 잠금은 갱신 SQL에서 확인한다. NotNull은 누락을 400으로 처리한다. */
