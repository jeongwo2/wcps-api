package com.ruda.wcp.module.system.position.dto.response;

import java.time.LocalDateTime;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruda.wcp.global.util.CamelHashMap;

/** 삭제 후에도 남는 변경 전후 기준정보 스냅샷. */
public record PositionHistoryResponse(
        Long id,
        @JsonProperty("action") String action,
        @JsonProperty("change_reason") String changeReason,
        @JsonProperty("before") PositionResponse before,
        @JsonProperty("after") PositionResponse after,
        @JsonProperty("changed_at") LocalDateTime changedAt,
        @JsonProperty("changed_by") String changedBy) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(PositionHistoryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static PositionHistoryResponse from(CamelHashMap row) {
        return new PositionHistoryResponse(row.getLong("historyId"), row.getString("actionCode"),
                row.getString("changeReason"),
                com.ruda.wcp.global.util.JsonUtils.fromJson(row.getString("beforeData"), PositionResponse.class),
                com.ruda.wcp.global.util.JsonUtils.fromJson(row.getString("afterData"), PositionResponse.class),
                row.getLocalDateTime("changedAt"), row.getString("changedBy"));
    }
}
