package com.ruda.wcp.module.access.usergroup.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.response.UserGroupMemberResponse
 * 프로그램 목적: 그룹 구성원 목록 응답. 구성원 매핑 + 사용자 정보(JOIN) 를 화면 형태로 변환한다.
 *  - 업무 설명: memberStatus 는 valid_to 와 기준일(오늘) 비교로 산출. version = updatedAt.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
public record UserGroupMemberResponse(
        Long userGroupMemberId,
        Long userId,
        String loginId,
        String userNm,
        String deptNm,
        String positionCode,
        String dutyCode,
        String positionNm,
        String dutyNm,
        String groupRoleCode,
        LocalDate validFrom,
        LocalDate validTo,
        String memberStatus,
        LocalDateTime version) {

    /** 조회 결과(CamelHashMap) + 기준일 → 응답 DTO. */
    public static UserGroupMemberResponse from(CamelHashMap row, LocalDate baseDate) {
        LocalDate validTo = row.getLocalDate("validTo");
        return new UserGroupMemberResponse(
                row.getLong("userGroupMemberId"),
                row.getLong("userId"),
                row.getString("loginId"),
                row.getString("userNm"),
                row.getString("deptNm"),
                row.getString("positionCode"),
                row.getString("dutyCode"),
                row.getString("positionNm"),
                row.getString("dutyNm"),
                row.getString("groupRoleCode"),
                row.getLocalDate("validFrom"),
                validTo,
                status(validTo, baseDate),
                row.getLocalDateTime("updatedAt"));
    }

    /** 종료일이 기준일 이전이면 종료, 아니면 활성. */
    private static String status(LocalDate validTo, LocalDate baseDate) {
        return (validTo != null && validTo.isBefore(baseDate)) ? "ENDED" : "ACTIVE";
    }
}
