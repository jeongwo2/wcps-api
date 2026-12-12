package com.ruda.wcp.module.content.board.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** 댓글 본문은 서버에서도 공백과 길이를 검증한다. */
public record PortalCommentRequest(@NotBlank @Size(max = 500) String body) {
}
