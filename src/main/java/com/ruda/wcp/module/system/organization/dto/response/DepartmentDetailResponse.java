package com.ruda.wcp.module.system.organization.dto.response;

import java.time.LocalDate;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.validation.YesNo;

/**
 * 부서 상세 (상위 부서명·설명·서버 계산 경로/깊이·소속 사용자 수·하위 부서 수·감사 정보).
 * version 은 수정 요청에 그대로 돌려보내는 낙관적 잠금 값(updated_at)이다. 등록·수정·상태 변경 응답으로도 재사용한다.
 */
public record DepartmentDetailResponse(
        Long deptId,
        Long parentId,
        String parentDeptNm,
        String deptCode,
        String deptNm,
        String deptDesc,
        String deptPath,
        Integer deptLevel,
        Integer sortOrdr,
        String useYn,
        Integer userCount,
        Integer childCount,
        LocalDateTime createdAt,
        String createdBy,
        LocalDateTime updatedAt,
        String updatedBy,
        LocalDateTime version,
        String deptNmEn, String deptTypeCode, String sourceCode, String portalVisibleYn, String approvalAutoYn,
        LocalDate validFrom, LocalDate validTo, Long managerUserId, String managerName,
        Integer primaryCount, Integer concurrentCount) {

    /** 상세 조회 결과(CamelHashMap) → 응답. 키는 DepartmentMapper.xml 컬럼·별칭의 camelCase. */
    public static DepartmentDetailResponse from(CamelHashMap row) {
        LocalDateTime updatedAt = row.getLocalDateTime("updatedAt");
        return new DepartmentDetailResponse(
                row.getLong("deptId"),
                row.getLong("parentId"),
                row.getString("parentDeptNm"),
                row.getString("deptCode"),
                row.getString("deptNm"),
                row.getString("deptDesc"),
                row.getString("deptPath"),
                row.getInteger("deptLevel"),
                row.getInteger("sortOrdr"),
                row.getString("useYn"),
                row.getInteger("userCount"),
                row.getInteger("childCount"),
                row.getLocalDateTime("createdAt"),
                row.getString("createdBy"),
                updatedAt,
                row.getString("updatedBy"),
                updatedAt, row.getString("deptNmEn"), row.getString("deptTypeCode", "TEAM"), row.getString("sourceCode", "LOCAL"),
                row.getString("portalVisibleYn", YesNo.Y), row.getString("approvalAutoYn", YesNo.N), row.getLocalDate("validFrom"),
                row.getLocalDate("validTo"), row.getLong("managerUserId"), row.getString("managerName"),
                row.getInt("primaryCount", 0), row.getInt("concurrentCount", 0));
    }
}
