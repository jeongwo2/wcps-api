package com.ruda.wcp.module.access.usergroup.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.response.UserGroupResponse
 * 프로그램 목적: 사용자그룹 목록·상세 응답. DB 조회 결과(CamelHashMap: 그룹 + 상위명 + 구성원/연계 수)를 화면 형태로 변환한다.
 *  - 업무 설명: version = updatedAt(낙관적 잠금). 목록·상세 공통.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
public record UserGroupResponse(
        Long userGroupId,
        String groupCode,
        String groupNm,
        String groupTypeCode,
        Long parentGroupId,
        String parentGroupNm,
        String groupDesc,
        LocalDate validFrom,
        LocalDate validTo,
        String useYn,
        Integer memberCount,
        Integer authCount,
        String updatedBy,
        LocalDateTime updatedAt,
        LocalDateTime version) {

    /** 조회 결과(CamelHashMap) → 응답 DTO. */
    public static UserGroupResponse from(CamelHashMap row) {
        LocalDateTime updatedAt = row.getLocalDateTime("updatedAt");
        return new UserGroupResponse(
                row.getLong("userGroupId"),
                row.getString("groupCode"),
                row.getString("groupNm"),
                row.getString("groupTypeCode"),
                row.getLong("parentGroupId"),
                row.getString("parentGroupNm"),
                row.getString("groupDesc"),
                row.getLocalDate("validFrom"),
                row.getLocalDate("validTo"),
                row.getString("useYn"),
                row.getInteger("memberCount"),
                row.getInteger("authCount"),
                row.getString("updatedBy"),
                updatedAt,
                updatedAt);
    }
}
