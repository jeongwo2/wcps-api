package com.ruda.wcp.module.operation.history.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.dto.response.UserHistoryResponse
 * 프로그램 목적: 사용자 변경·접속 이력 1건 응답. 이름·IP 는 서버에서 마스킹한다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record UserHistoryResponse(
        String rowKey,
        LocalDateTime changedAt,
        String loginId,
        String userName,
        String actionCode,
        String detail,
        String changedBy,
        String ip) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(UserHistoryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static UserHistoryResponse from(CamelHashMap row) {
        return new UserHistoryResponse(row.getString("rowKey"), row.getLocalDateTime("changedAt"), row.getString("loginId"),
                MaskingUtils.maskName(row.getString("userName")), row.getString("actionCode"), row.getString("detail"),
                row.getString("changedBy"), MaskingUtils.maskIp(row.getString("connectIp")));
    }
}
