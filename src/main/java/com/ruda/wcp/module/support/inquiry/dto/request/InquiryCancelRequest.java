package com.ruda.wcp.module.support.inquiry.dto.request;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotNull;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.dto.request.InquiryCancelRequest
 * 프로그램 목적: 문의 취소에는 버전만 받는다.
 * 주요 기능: 필수 버전 / 코딩 순서: 바인딩 → 검증 → Service
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
public record InquiryCancelRequest(@NotNull LocalDateTime version) {
}

/* [코드 리뷰] 상태는 서버가 CANCELED로 결정한다.
 * [초보자 핵심 개념] record는 불변 DTO다. 취소는 물리 삭제가 아니다. */
