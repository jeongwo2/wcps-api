/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.response.PortalPostResponse
 * 프로그램 목적: 게시글 목록·상세 1건.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 기본 정보 2) 상태·추천·첨부 3) 댓글·이전/다음 글
 * 코딩 순서 : @Builder record
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruda.wcp.module.content.attachment.dto.AttachmentResponse;

import lombok.Builder;

/**
 * id·boardId·title·body·authorName·mine·createdAt·views·commentCount·comments 는 기존 화면 계약이다.
 * 남의 비공개 글은 제목을 안내 문구로 바꾸고 나머지 값은 비운다.
 */
@Builder
public record PortalPostResponse(Long id, Long boardId, String title, String body, String authorName, String department,
        boolean mine, LocalDateTime createdAt, LocalDateTime updatedAt, Integer views, Integer commentCount,
        List<PortalCommentResponse> comments, String categoryName, boolean fixed,
        @JsonProperty("private") boolean secret, boolean anonymous, String status, String modReason, Integer likeCount,
        boolean liked, Integer fileCount, List<AttachmentResponse> files, boolean commentAllowed, Neighbor prevPost,
        Neighbor nextPost) {

    /** 이전 글·다음 글 링크. */
    public record Neighbor(Long id, String title) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 게시글 표시 데이터. 데이터 흐름: Service 조립 → JSON.
 *
 * [초보자 핵심 개념]
 * 1) @Builder : 항목이 많은 객체를 이름을 지정해 만든다.
 * 2) @JsonProperty : 자바 예약어(private)를 JSON 이름으로 쓴다.
 * ============================================================================
 */
