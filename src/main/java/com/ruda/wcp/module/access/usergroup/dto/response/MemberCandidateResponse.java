package com.ruda.wcp.module.access.usergroup.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.response.MemberCandidateResponse
 * 프로그램 목적: 구성원 후보(사용자) 조회 응답. 사용자 기본정보 + 그룹 포함 여부(includedYn).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
public record MemberCandidateResponse(
        Long userId,
        String loginId,
        String userNm,
        String deptNm,
        String positionCode,
        String dutyCode,
        String positionNm,
        String dutyNm,
        String includedYn) {

    /** 조회 결과(CamelHashMap) → 응답 DTO. includedYn = 활성 구성원이면 Y. */
    public static MemberCandidateResponse from(CamelHashMap row) {
        return new MemberCandidateResponse(
                row.getLong("userId"),
                row.getString("loginId"),
                row.getString("userNm"),
                row.getString("deptNm"),
                row.getString("positionCode"),
                row.getString("dutyCode"),
                row.getString("positionNm"),
                row.getString("dutyNm"),
                row.getString("includedYn"));
    }
}
