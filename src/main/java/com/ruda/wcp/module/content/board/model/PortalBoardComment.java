package com.ruda.wcp.module.content.board.model;

import com.ruda.wcp.global.model.BaseAuditModel;
import lombok.Getter;
import lombok.Setter;

/** 댓글 저장 파라미터. */
@Getter
@Setter
public class PortalBoardComment extends BaseAuditModel {
    private Long commentId;
    private Long postId;
    private Long authorId;
    private String body;
}
