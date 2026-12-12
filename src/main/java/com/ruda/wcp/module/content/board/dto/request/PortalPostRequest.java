package com.ruda.wcp.module.content.board.dto.request;

import com.ruda.wcp.module.content.board.model.PortalBoardPost;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 게시물 저장 입력. 작성자와 감사 정보는 요청에서 받지 않는다. */
public record PortalPostRequest(
    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
        @NotNull @Positive Long boardId,
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 2000) String body) {
    public PortalBoardPost toModel() {
        PortalBoardPost post = new PortalBoardPost();
        post.setBoardId(boardId);
        post.setTitle(title.trim());
        post.setBody(body.trim());
        return post;
    }
}
