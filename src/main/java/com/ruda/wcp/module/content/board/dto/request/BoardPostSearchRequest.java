package com.ruda.wcp.module.content.board.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.UpperSnakeCode;

import com.ruda.wcp.module.content.board.BoardPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.request.BoardPostSearchRequest
 * 프로그램 목적: 게시물 검색 조건. 정렬은 등록 일시 최신순 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class BoardPostSearchRequest extends PageCondition {

    @Size(max = 100)
    private String title; // 제목 부분 일치

    @UpperSnakeCode
    @Size(max = 30)
    private String boardCode;

    @Pattern(regexp = BoardPatterns.POST_STATUS)
    private String postStatusCode;
}
