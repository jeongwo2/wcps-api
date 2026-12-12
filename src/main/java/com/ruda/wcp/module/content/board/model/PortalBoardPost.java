package com.ruda.wcp.module.content.board.model;

import com.ruda.wcp.global.model.BaseAuditModel;
import lombok.Getter;
import lombok.Setter;

/** 게시글 저장 파라미터. 작성자는 로그인 사용자에서 결정한다. */
@Getter
@Setter
public class PortalBoardPost extends BaseAuditModel {
    private Long postId;
    private Long boardId;
    private Long authorId;
    private String title;
    private String body;
}
