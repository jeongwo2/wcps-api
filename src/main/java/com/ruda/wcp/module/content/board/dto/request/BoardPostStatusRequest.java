package com.ruda.wcp.module.content.board.dto.request;

import jakarta.validation.constraints.NotBlank;
import com.ruda.wcp.module.content.board.BoardPatterns;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.request.BoardPostStatusRequest
 * 프로그램 목적: 게시물 상태(정상·블라인드) 변경 요청. PK 는 URL 경로로 받는다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class BoardPostStatusRequest {

    @NotBlank
    @Pattern(regexp = BoardPatterns.POST_STATUS)
    private String postStatusCode;
}
