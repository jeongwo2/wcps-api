package com.ruda.wcp.module.content.notification.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.dto.response.NotificationHistoryResponse
 * 프로그램 목적: 알림 발송 이력 1건 응답. 수신자 주소는 서버에서 마스킹한다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record NotificationHistoryResponse(
        Long ntcnHisId,
        LocalDateTime sentAt,
        String tmplCode,
        String sendTypeCode,
        String receiverAddr,
        String sendStatusCode,
        String errDesc) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(NotificationHistoryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static NotificationHistoryResponse from(CamelHashMap row) {
        String type = row.getString("sendTypeCode");
        return new NotificationHistoryResponse(
                row.getLong("ntcnHisId"),
                row.getLocalDateTime("sentAt"),
                row.getString("tmplCode"),
                type,
                maskReceiver(type, row.getString("receiverAddr")),
                row.getString("sendStatusCode"),
                row.getString("errDesc"));
    }

    /** 수신자 주소는 채널별로 마스킹해 내려보낸다 (이메일·전화번호). 푸시 토큰 등은 앞 4자만 남긴다 */
    private static String maskReceiver(String sendType, String address) {
        if (address == null) {
            return null;
        }
        return switch (sendType == null ? "" : sendType) {
            case "EMAIL" -> MaskingUtils.maskEmail(address);
            case "SMS" -> MaskingUtils.maskPhone(address);
            default -> address.length() <= 4 ? "****" : address.substring(0, 4) + "****";
        };
    }
}
