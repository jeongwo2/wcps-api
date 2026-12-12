package com.ruda.wcp.module.content.board.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.response.BoardPostResponse
 * 프로그램 목적: 게시물 1건 응답. 작성자 이름은 서버에서 마스킹하고 본문은 내려보내지 않는다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record BoardPostResponse(
        Long postId,
        String boardCode,
        String boardNm,
        String postTitle,
        String authorName,
        LocalDateTime createdAt,
        Integer viewCnt,
        Integer commentCnt,
        String postStatusCode) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(BoardPostResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static BoardPostResponse from(CamelHashMap row) {
        return new BoardPostResponse(
                row.getLong("postId"),
                row.getString("boardCode"),
                row.getString("boardNm"),
                row.getString("postTitle"),
                MaskingUtils.maskName(row.getString("authorName")), // 작성자 이름은 서버에서 마스킹
                row.getLocalDateTime("createdAt"),
                row.getInteger("viewCnt"),
                row.getInteger("commentCnt"),
                row.getString("postStatusCode"));
    }
}
