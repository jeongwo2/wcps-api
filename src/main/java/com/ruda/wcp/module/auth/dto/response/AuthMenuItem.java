package com.ruda.wcp.module.auth.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruda.wcp.global.util.CamelHashMap;

/** 로그인 후 사이드바를 구성하는 허용 메뉴 항목. */
public record AuthMenuItem(
        @JsonProperty("menu_id") Long menuId,
        @JsonProperty("parent_menu_id") Long parentMenuId,
        String code,
        String name,
        String type,
        String path,
        @JsonProperty("sort_order") Integer sortOrder) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(AuthMenuItem)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param menu 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static AuthMenuItem from(CamelHashMap menu) {
        return new AuthMenuItem(menu.getLong("menuId"), menu.getLong("parentMenuId"), menu.getString("menuCode"),
                menu.getString("menuNm"), menu.getString("menuTypeCode"), menu.getString("menuUrl"),
                menu.getInteger("sortOrdr"));
    }
}
