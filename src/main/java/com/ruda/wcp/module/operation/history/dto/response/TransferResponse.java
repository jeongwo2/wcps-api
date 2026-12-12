package com.ruda.wcp.module.operation.history.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.dto.response.TransferResponse
 * 프로그램 목적: 부서 발령·이동 이력 1건 응답. 이름은 서버에서 마스킹한다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record TransferResponse(
        Long transferId,
        LocalDate effectiveDate,
        String loginId,
        String userName,
        String typeCode,
        String fromDept,
        String toDept,
        String fromPos,
        String toPos,
        String statusCode) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(TransferResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static TransferResponse from(CamelHashMap row) {
        return new TransferResponse(row.getLong("transferId"), row.getLocalDate("effectiveDate"), row.getString("loginId"),
                MaskingUtils.maskName(row.getString("userName")), row.getString("transferTypeCode"), row.getString("fromDept"),
                row.getString("toDept"), row.getString("fromPosNm"), row.getString("toPosNm"), row.getString("transferStatusCode"));
    }
}
