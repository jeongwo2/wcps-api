package com.ruda.wcp.module.content.board.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/** 사용자에게 노출할 사용 중인 게시판. */
public record PortalBoardResponse(Long id, String name) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(PortalBoardResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static PortalBoardResponse from(CamelHashMap row) {
        return new PortalBoardResponse(row.getLong("boardId"), row.getString("boardNm"));
    }
}
