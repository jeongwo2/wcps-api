package com.ruda.wcp.module.access.role.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 권한그룹 선택 목록 1건 (사용자 관리 등록·수정 화면의 권한그룹 선택).
 *
 * @param authorGrpId   권한그룹 PK (사용자 등록·수정 요청의 authorGrpIds 값)
 * @param authorGrpCode 권한그룹 코드
 * @param authorGrpNm   권한그룹명
 */
public record RoleOptionResponse(Long authorGrpId, String authorGrpCode, String authorGrpNm) {

    // [변경 2026.11.12] AuthorGroup 모델 → 조회 결과 CamelHashMap 에서 변환 (선택 목록은 3개 컬럼만 조회)
    public static RoleOptionResponse from(CamelHashMap row) {
        return new RoleOptionResponse(row.getLong("authorGrpId"), row.getString("authorGrpCode"), row.getString("authorGrpNm"));
    }
}
