/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.request.PortalCommentRequest
 * 프로그램 목적: 댓글·답글 등록과 수정 요청.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 내용 길이 2) 답글 대상 3) 동시 수정 확인
 * 코딩 순서 : record 선언
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.dto.request;

import java.time.LocalDateTime;

import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PortalCommentRequest(
        @NotBlank @Size(max = 1000) String body,
        @Positive Long parentCommentId,   // 답글일 때만
        @YesNo String anonymousYn,        // 익명 허용 게시판에서만 Y
        LocalDateTime version) {          // 수정 때만
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 댓글 입력 검증. 데이터 흐름: JSON → Service.
 *
 * [초보자 핵심 개념]
 * 1) record : 요청 값을 담는 불변 객체.
 * 2) 답글 1단계 : 부모 댓글이 있는 댓글에는 다시 답글을 달 수 없다.
 * ============================================================================
 */
