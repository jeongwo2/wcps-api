package com.ruda.wcp.module.operation.history.dto.response;

import java.time.LocalDateTime;
import java.util.Map;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.global.validation.YesNo;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.history.dto.response.MasterChangeResponse
 * 프로그램 목적: 기준정보 변경 이력 1건 응답. 복원 가능 여부(restorable)를 함께 내려보낸다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record MasterChangeResponse(
        Long changeHisId,
        LocalDateTime changedAt,
        String targetCode,
        String targetKey,
        String actionCode,
        String beforeText,
        String afterText,
        String changedBy,
        String restoredYn,
        boolean restorable,
        String changeReason, // 변경 사유(없으면 null)
        String connectIp) { // 처리 요청 IP(마스킹, 없으면 null)

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(MasterChangeResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static MasterChangeResponse from(CamelHashMap row) {
        boolean restorable = "CODE".equals(row.getString("targetCode")) && "UPDATE".equals(row.getString("actionCode"))
                && !YesNo.Y.equals(row.getString("restoredYn")) && row.getString("beforeVal") != null;
        return new MasterChangeResponse(row.getLong("changeHisId"), row.getLocalDateTime("changedAt"), row.getString("targetCode"),
                row.getString("targetKey"), row.getString("actionCode"), describe(row.getString("beforeVal")),
                describe(row.getString("afterVal")), row.getString("changedBy"), row.getString("restoredYn"), restorable,
                row.getString("changeReason"), MaskingUtils.maskIp(row.getString("connectIp")));
    }

    /** 복원용 JSON 을 사람이 읽는 한 줄로 바꾼다. JSON 이 아니면 원문을 그대로 쓴다 */
    private static String describe(String json) {
        if (json == null || json.isBlank()) {
            return "-";
        }
        if (!JsonUtils.isValidJson(json)) {
            return json;
        }
        Map<String, Object> map = JsonUtils.toMap(json);
        return "코드값 " + map.getOrDefault("codeVal", "-") + " · 코드명 " + map.getOrDefault("codeNm", "-")
                + " · 정렬 " + map.getOrDefault("sortOrdr", "-") + " · 사용 " + map.getOrDefault("useYn", "-");
    }
}
