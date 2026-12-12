package com.ruda.wcp.module.system.organization.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 부서 선택 목록 1건 (화면이 parentId 로 트리를 구성한다).
 *
 * @param deptId    부서 PK (사용자 등록·수정 요청의 deptId 값)
 * @param parentId  상위 부서 PK (최상위는 null)
 * @param deptCode  부서 코드
 * @param deptNm    부서명
 * @param deptLevel 계층 깊이 (최상위 1)
 */
public record DepartmentOptionResponse(Long deptId, Long parentId, String deptCode, String deptNm, Integer deptLevel) {

    // [변경 2026.11.12] 선택 목록 전용 모델(Department) 제거 → 조회 결과 CamelHashMap 에서 변환
    public static DepartmentOptionResponse from(CamelHashMap row) {
        return new DepartmentOptionResponse(row.getLong("deptId"), row.getLong("parentId"), row.getString("deptCode"),
                row.getString("deptNm"), row.getInteger("deptLevel"));
    }
}
