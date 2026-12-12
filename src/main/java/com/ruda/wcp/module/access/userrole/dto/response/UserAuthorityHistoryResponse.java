package com.ruda.wcp.module.access.userrole.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 사용자 권한 변경 이력 1건.
 *  - 사용처: 권한별 사원 > 변경 이력 (GET /api/access/users/{userId}/authority-history)
 */
public record UserAuthorityHistoryResponse(
        Long userAuthorHisId,
        Long sysId,
        String sysNm,
        Long authorGrpId,
        String authorGrpNm,
        String actionCode,
        LocalDate validFrom,
        LocalDate validTo,
        LocalDate prevValidFrom,
        LocalDate prevValidTo,
        String changeReason,
        LocalDateTime createdAt,
        String createdBy) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(UserAuthorityHistoryResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static UserAuthorityHistoryResponse from(CamelHashMap row) {
        return new UserAuthorityHistoryResponse(
                row.getLong("userAuthorHisId"),
                row.getLong("sysId"),
                row.getString("sysNm"),
                row.getLong("authorGrpId"),
                row.getString("authorGrpNm"),
                row.getString("actionCode"),
                row.getLocalDate("validFrom"),
                row.getLocalDate("validTo"),
                row.getLocalDate("prevValidFrom"),
                row.getLocalDate("prevValidTo"),
                row.getString("changeReason"),
                row.getLocalDateTime("createdAt"),
                row.getString("createdBy"));
    }
}
