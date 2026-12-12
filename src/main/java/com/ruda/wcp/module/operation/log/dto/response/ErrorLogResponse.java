package com.ruda.wcp.module.operation.log.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.dto.response.ErrorLogResponse
 * 프로그램 목적: 시스템 오류 로그 1건 응답. 스택트레이스·예외 클래스·상세 내용은 화면에 내려보내지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record ErrorLogResponse(
        Long id,
        LocalDateTime occurredAt,
        String traceId,
        String errorCode,
        String httpMethod,
        String uri,
        Integer httpStatus,
        Long elapsedMs,
        String status) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(ErrorLogResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static ErrorLogResponse from(CamelHashMap row) {
        return new ErrorLogResponse(
                row.getLong("sysLogId"),
                row.getLocalDateTime("createdAt"),
                row.getString("traceId"),
                row.getString("errorCode"),
                row.getString("httpMethod"),
                row.getString("reqUrl"),
                row.getInteger("httpStatus"),
                row.getLong("elapsedMs"),
                row.getString("processStatusCode"));
    }
}
