package com.ruda.wcp.module.access.menu.dto.response;

import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menu.dto.response.MenuTreeResponse
 * 프로그램 목적: 메뉴 트리 노드 1개 (하위 메뉴 children 포함).
 *  - 업무 설명: MenuService 가 ListUtils.buildTree 로 CamelHashMap 행에 children 을 채운 뒤 이 DTO 로 변환한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 */
public record MenuTreeResponse(
        Long menuId,
        Long parentMenuId,
        String menuCode,
        String menuNm,
        String menuTypeCode,
        String menuUrl,
        String iconCode,
        Integer sortOrdr,
        String displayYn,
        String useYn,
        List<MenuTreeResponse> children) {

    /** 트리 조립 시 하위 목록을 담는 CamelHashMap 키 */
    public static final String CHILDREN_KEY = "children";

    public MenuTreeResponse {
        children = List.copyOf(children); // 변경 불가 복사본
    }

    /**
     * 메소드명 : from
     * 하는 일  : children 이 채워진 조회 행 → 트리 노드 (하위까지 재귀 변환)
     * @param row MenuMapper.selectMenuList 결과 1행 (+ children)
     * @return 트리 노드
     */
    public static MenuTreeResponse from(CamelHashMap row) {
        // 하위 목록은 공통 CamelHashMap.getMapList 로 꺼낸다
        List<MenuTreeResponse> children = row.getMapList(CHILDREN_KEY).stream().map(MenuTreeResponse::from).toList();
        return new MenuTreeResponse(
                row.getLong("menuId"),
                row.getLong("parentMenuId"),
                row.getString("menuCode"),
                row.getString("menuNm"),
                row.getString("menuTypeCode"),
                row.getString("menuUrl"),
                row.getString("iconCode"),
                row.getInteger("sortOrdr"),
                row.getString("displayYn"),
                row.getString("useYn"),
                children);
    }
}

/* ============================================================================
 * [코드 리뷰] 메뉴 트리 응답. 데이터 흐름: selectMenuList(평면) → ListUtils.buildTree(children 채움) → from(재귀) → JSON 트리.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 재귀 : 자기 자신(from)을 다시 호출해 하위 메뉴를 같은 방식으로 변환한다. 깊이가 몇 단계든 같은 코드로 처리된다.
 * 2) 패턴 매칭 instanceof : "List 이면 list 변수로 받아 쓴다"를 한 줄로 쓴다. 형 변환 실수를 줄인다.
 * ============================================================================
 */
