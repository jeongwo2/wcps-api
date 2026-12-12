package com.ruda.wcp.module.access.userrole.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.validation.YesNo;

/**
 * 특정 시스템의 권한그룹 1건 + 대상 사용자 부여 여부. 화면에서 미부여/부여 그룹을 구분해 표시한다.
 *  - 사용처: 권한별 사원 (GET /api/access/systems/{sysId}/role-groups?userId=)
 *
 * @param granted      대상 사용자에게 이미 부여됐는지 여부
 * @param userAuthorId 부여됐다면 매핑 PK (기간변경·회수 대상), 미부여면 null
 * @param version      부여됐다면 매핑 updated_at (낙관적 잠금), 미부여면 null
 */
public record SystemRoleGroupResponse(
        Long authorGrpId,
        String authorGrpCode,
        String authorGrpNm,
        String authorDesc,
        boolean granted,
        Long userAuthorId,
        LocalDate validFrom,
        LocalDate validTo,
        LocalDateTime version) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(SystemRoleGroupResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static SystemRoleGroupResponse from(CamelHashMap row) {
        Long userAuthorId = row.getLong("userAuthorId");
        return new SystemRoleGroupResponse(
                row.getLong("authorGrpId"),
                row.getString("authorGrpCode"),
                row.getString("authorGrpNm"),
                row.getString("authorDesc"),
                YesNo.Y.equals(row.getString("grantedYn")),
                userAuthorId,
                row.getLocalDate("validFrom"),
                row.getLocalDate("validTo"),
                row.getLocalDateTime("updatedAt"));
    }
}
