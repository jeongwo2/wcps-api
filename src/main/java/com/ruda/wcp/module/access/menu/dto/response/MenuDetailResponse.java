package com.ruda.wcp.module.access.menu.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 메뉴 상세 (상위 메뉴명·감사 정보 포함). version 은 수정 요청에 그대로 돌려보내는 낙관적 잠금 값(updated_at)이다.
 */
public record MenuDetailResponse(
        Long menuId,
        Long sysId,
        Long parentMenuId,
        String parentMenuNm,
        String menuCode,
        String menuNm,
        String menuTypeCode,
        String menuUrl,
        String iconCode,
        Integer sortOrdr,
        String displayYn,
        String useYn,
        LocalDateTime createdAt,
        String createdBy,
        LocalDateTime updatedAt,
        String updatedBy,
        LocalDateTime version) {

    /** 상세 조회 결과(CamelHashMap) → 응답. 키는 MenuMapper.xml 컬럼·별칭의 camelCase. */
    public static MenuDetailResponse from(CamelHashMap row) {
        LocalDateTime updatedAt = row.getLocalDateTime("updatedAt");
        return new MenuDetailResponse(
                row.getLong("menuId"),
                row.getLong("sysId"),
                row.getLong("parentMenuId"),
                row.getString("parentMenuNm"),
                row.getString("menuCode"),
                row.getString("menuNm"),
                row.getString("menuTypeCode"),
                row.getString("menuUrl"),
                row.getString("iconCode"),
                row.getInteger("sortOrdr"),
                row.getString("displayYn"),
                row.getString("useYn"),
                row.getLocalDateTime("createdAt"),
                row.getString("createdBy"),
                updatedAt,
                row.getString("updatedBy"),
                updatedAt);
    }
}
