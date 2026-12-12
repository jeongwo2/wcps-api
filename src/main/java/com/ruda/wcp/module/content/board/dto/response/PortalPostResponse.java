package com.ruda.wcp.module.content.board.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/** 게시글 표시 정보. 목록에서는 본문과 댓글을 제공하지 않는다. */
public record PortalPostResponse(Long id, Long boardId, String title, String body, String authorName,
        boolean mine, LocalDateTime createdAt, Integer views, Integer commentCount, List<PortalCommentResponse> comments) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(PortalPostResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @param userId 입력값
     * @param comments 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static PortalPostResponse from(CamelHashMap row, Long userId, List<PortalCommentResponse> comments) {
        return new PortalPostResponse(row.getLong("postId"), row.getLong("boardId"), row.getString("title"),
                row.getString("body"), MaskingUtils.maskName(row.getString("authorName")),
                userId.equals(row.getLong("authorId")), row.getLocalDateTime("createdAt"),
                row.getInteger("views"), row.getInteger("commentCount"), comments);
    }
}
