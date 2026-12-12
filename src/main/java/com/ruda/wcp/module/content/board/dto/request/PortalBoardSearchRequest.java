package com.ruda.wcp.module.content.board.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 사용자 게시물 검색 조건. 페이징 범위는 공통 PageCondition을 따른다. */
@Getter
@Setter
public class PortalBoardSearchRequest extends PageCondition {
    @Positive
    private Long boardId;
    @Size(max = 100)
    private String keyword;
}
