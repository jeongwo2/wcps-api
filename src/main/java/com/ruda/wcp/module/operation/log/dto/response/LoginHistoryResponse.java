package com.ruda.wcp.module.operation.log.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.dto.response.LoginHistoryResponse
 * 프로그램 목적: 사용자 접속 이력 1건 응답. IP 는 서버에서 마스킹해 내려보낸다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record LoginHistoryResponse(
        Long id,
        LocalDateTime loggedAt,
        String loginId,
        String loginType,
        String result,
        String ip,
        String userAgent) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(LoginHistoryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static LoginHistoryResponse from(CamelHashMap row) {
        return new LoginHistoryResponse(
                row.getLong("userLgnHisId"),
                row.getLocalDateTime("createdAt"),
                row.getString("attemptedLoginId"),
                row.getString("loginTypeCode"),
                row.getString("resultCode"),
                MaskingUtils.maskIp(row.getString("connectIp")),
                row.getString("userAgent"));
    }
}
