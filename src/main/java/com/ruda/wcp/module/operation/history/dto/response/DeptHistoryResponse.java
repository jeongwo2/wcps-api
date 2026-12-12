package com.ruda.wcp.module.operation.history.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.dto.response.DeptHistoryResponse
 * 프로그램 목적: 조직 개편 이력 1건 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record DeptHistoryResponse(
        Long deptHisId,
        LocalDateTime changedAt,
        String deptCode,
        String deptNm,
        String actionCode,
        String beforeVal,
        String afterVal,
        String reason,
        String changedBy) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(DeptHistoryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static DeptHistoryResponse from(CamelHashMap row) {
        return new DeptHistoryResponse(row.getLong("deptHisId"), row.getLocalDateTime("changedAt"), row.getString("deptCode"),
                row.getString("deptNm"), row.getString("actionCode"), row.getString("beforeVal"), row.getString("afterVal"),
                row.getString("changeReason"), row.getString("changedBy"));
    }
}
