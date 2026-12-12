package com.ruda.wcp.module.operation.check.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.check.dto.response.OpsCheckResponse
 * 프로그램 목적: 점검 항목 1건 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record OpsCheckResponse(
        Long checkId,
        String checkCode,
        String checkNm,
        String checkTypeCode,
        String scheduleDesc,
        LocalDateTime lastRunAt,
        String lastResultCode,
        String lastDetail,
        LocalDateTime runRequestedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(OpsCheckResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param check 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static OpsCheckResponse from(CamelHashMap check) {
        return new OpsCheckResponse(check.getLong("checkId"), check.getString("checkCode"), check.getString("checkNm"),
                check.getString("checkTypeCode"), check.getString("scheduleDesc"), check.getLocalDateTime("lastRunAt"),
                check.getString("lastResultCode"), check.getString("lastDetail"), check.getLocalDateTime("runRequestedAt"));
    }
}
