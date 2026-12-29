package com.ruda.wcp.module.master.message.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.message.dto.response.MessageResponse
 * 프로그램 목적: 공통메시지 1건 응답. 한국어·영어 문구를 한 건으로 묶어 내려보낸다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record MessageResponse(
        String msgCode,
        String msgTypeCode,
        String msgKo,
        String msgEn,
        String msgJa,
        String useYn,
        LocalDateTime updatedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(MessageResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static MessageResponse from(CamelHashMap row) {
        return new MessageResponse(
                row.getString("msgCode"),
                row.getString("msgTypeCode"),
                row.getString("msgKo"),
                row.getString("msgEn"),
                row.getString("msgJa"),
                row.getString("useYn"),
                row.getLocalDateTime("updatedAt"));
    }
}
