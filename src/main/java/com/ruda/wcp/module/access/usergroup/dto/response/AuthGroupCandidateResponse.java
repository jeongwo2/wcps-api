package com.ruda.wcp.module.access.usergroup.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.response.AuthGroupCandidateResponse
 * 프로그램 목적: 권한그룹 후보 조회 응답. 권한그룹 기본정보 + 현재 연계 여부(linkedYn).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
public record AuthGroupCandidateResponse(
        Long authorGrpId,
        String authorGrpCode,
        String authorGrpNm,
        String linkedYn) {

    /** 조회 결과(CamelHashMap) → 응답 DTO. linkedYn = 활성 연계가 있으면 Y. */
    public static AuthGroupCandidateResponse from(CamelHashMap row) {
        return new AuthGroupCandidateResponse(
                row.getLong("authorGrpId"),
                row.getString("authorGrpCode"),
                row.getString("authorGrpNm"),
                row.getString("linkedYn"));
    }
}
