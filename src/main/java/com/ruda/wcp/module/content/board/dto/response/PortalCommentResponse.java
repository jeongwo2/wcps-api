package com.ruda.wcp.module.content.board.dto.response;

import java.time.LocalDateTime;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/** 댓글 내용과 본인 여부. 사용자 ID는 노출하지 않는다. */
public record PortalCommentResponse(Long id, String authorName, boolean mine, String body, LocalDateTime createdAt) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(PortalCommentResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @param userId 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static PortalCommentResponse from(CamelHashMap row, Long userId) {
        return new PortalCommentResponse(row.getLong("commentId"), MaskingUtils.maskName(row.getString("authorName")),
                userId.equals(row.getLong("authorId")), row.getString("body"), row.getLocalDateTime("createdAt"));
    }
}
