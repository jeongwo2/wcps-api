package com.ruda.wcp.module.system.organization.dto.response;

import java.time.LocalDate;

import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.validation.YesNo;

/**
 * 부서 트리 노드 1개 (하위 부서 children 포함). 화면은 부모·자식 관계를 따로 계산하지 않고 이 계층 JSON 을 그대로 그린다.
 * DepartmentService 가 ListUtils.buildTree 로 CamelHashMap 행에 children 을 채운 뒤 변환한다.
 */
public record DepartmentTreeResponse(
        Long deptId,
        Long parentId,
        String deptCode,
        String deptNm,
        Integer deptLevel,
        Integer sortOrdr,
        String useYn,
        List<DepartmentTreeResponse> children, String sourceCode, int primaryCount, String portalVisibleYn,
        LocalDate validFrom, LocalDate validTo) {

    /** 트리 조립 시 하위 목록을 담는 CamelHashMap 키 */
    public static final String CHILDREN_KEY = "children";

    public DepartmentTreeResponse {
        children = List.copyOf(children); // 변경 불가 복사본
    }

    /** children 이 채워진 조회 행 → 트리 노드 (하위까지 재귀 변환, 하위 목록은 공통 CamelHashMap.getMapList). */
    public static DepartmentTreeResponse from(CamelHashMap row) {
        return new DepartmentTreeResponse(
                row.getLong("deptId"),
                row.getLong("parentId"),
                row.getString("deptCode"),
                row.getString("deptNm"),
                row.getInteger("deptLevel"),
                row.getInteger("sortOrdr"),
                row.getString("useYn"),
                row.getMapList(CHILDREN_KEY).stream().map(DepartmentTreeResponse::from).toList(), row.getString("sourceCode", "LOCAL"), row.getInt("primaryCount", 0),
                row.getString("portalVisibleYn", YesNo.Y), row.getLocalDate("validFrom"), row.getLocalDate("validTo"));
    }
}
