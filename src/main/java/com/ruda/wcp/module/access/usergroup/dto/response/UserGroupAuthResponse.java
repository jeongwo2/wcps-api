package com.ruda.wcp.module.access.usergroup.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.response.UserGroupAuthResponse
 * 프로그램 목적: 그룹에 연계된 권한그룹 목록 응답. 연계 매핑 + 권한그룹 정보(JOIN).
 *  - 업무 설명: version = updatedAt(낙관적 잠금, 연계 종료 시 사용).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
public record UserGroupAuthResponse(
        Long userGroupAuthId,
        Long authorGrpId,
        String authorGrpCode,
        String authorGrpNm,
        String dataScopeCode,
        LocalDate validFrom,
        LocalDate validTo,
        LocalDateTime version) {

    /** 조회 결과(CamelHashMap) → 응답 DTO. */
    public static UserGroupAuthResponse from(CamelHashMap row) {
        return new UserGroupAuthResponse(
                row.getLong("userGroupAuthId"),
                row.getLong("authorGrpId"),
                row.getString("authorGrpCode"),
                row.getString("authorGrpNm"),
                row.getString("dataScopeCode"),
                row.getLocalDate("validFrom"),
                row.getLocalDate("validTo"),
                row.getLocalDateTime("updatedAt"));
    }
}
