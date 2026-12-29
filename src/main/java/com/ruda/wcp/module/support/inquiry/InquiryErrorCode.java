package com.ruda.wcp.module.support.inquiry;

import org.springframework.http.HttpStatus;
import com.ruda.wcp.global.exception.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.InquiryErrorCode
 * 프로그램 목적: 문의 상태·동시 수정 충돌을 구분한다.
 * 주요 기능: 상태 오류, 버전 충돌 / 코딩 순서: Service → 공통 예외 처리
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum InquiryErrorCode implements ErrorCode {
    INVALID_STATE(HttpStatus.CONFLICT, "INQ_001", "접수 상태의 문의만 수정하거나 취소할 수 있습니다."),
    VERSION_CONFLICT(HttpStatus.CONFLICT, "INQ_002", "다른 요청이 먼저 변경했습니다. 다시 조회한 뒤 처리해 주세요."),
    NOT_CLOSABLE(HttpStatus.CONFLICT, "INQ_003", "답변 완료 상태의 문의만 종료할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}

/* [코드 리뷰] 존재·소유권 오류는 CommonErrorCode를 재사용한다.
 * [초보자 핵심 개념] enum은 오류 종류를 제한한다. 409는 현재 데이터와 요청의 충돌이다. */
