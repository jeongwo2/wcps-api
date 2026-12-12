package com.ruda.wcp.module.operation.log.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.dto.response.AuthorityHistoryResponse
 * 프로그램 목적: 사용자 권한 변경 이력 1건 응답.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record AuthorityHistoryResponse(
        Long id,
        LocalDateTime changedAt,
        String targetLoginId,
        String actionCode,
        String roleCode,
        String roleName,
        LocalDate validFrom,
        LocalDate validTo,
        String reason,
        String changedBy) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(AuthorityHistoryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static AuthorityHistoryResponse from(CamelHashMap row) {
        return new AuthorityHistoryResponse(
                row.getLong("userAuthorHisId"),
                row.getLocalDateTime("createdAt"),
                row.getString("targetLoginId"),
                row.getString("actionCode"),
                row.getString("authorGrpCode"),
                row.getString("authorGrpNm"),
                row.getLocalDate("validFrom"),
                row.getLocalDate("validTo"),
                row.getString("changeReason"),
                row.getString("createdBy"));
    }
}
