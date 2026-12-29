package com.ruda.wcp.module.support.inquiry.dto.request;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotNull;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.dto.request.InquiryCloseRequest
 * 프로그램 목적: 문의 종료([해결됐어요])에는 화면이 가진 버전만 받는다.
 * 주요 기능: 필수 버전 / 코딩 순서: 바인딩 → 검증 → Service
 * 변경이력: 2026.12.24 문의 종료 전환 신규
 * ============================================================================
 */
public record InquiryCloseRequest(@NotNull LocalDateTime version) {
}

/* [코드 리뷰] 종료 상태는 서버가 결정한다. 요청 본문으로 상태·작성자를 받지 않는다(과다 할당 방지).
 * [초보자 핵심 개념] version은 updated_at 값으로, 다른 요청이 먼저 바꿨는지(낙관적 잠금)를 확인한다. */
