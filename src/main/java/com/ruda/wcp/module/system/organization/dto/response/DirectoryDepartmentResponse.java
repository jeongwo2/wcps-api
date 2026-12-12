package com.ruda.wcp.module.system.organization.dto.response;

import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 파일명: DirectoryDepartmentResponse
 * 프로그램 목적: 일반 사용자에게 노출할 조직도 항목만 반환한다.
 * 주요 기능: 부서 계층 응답 변환
 * 코딩 순서: 부서 조회 → children 조립 → 응답 변환
 * 변경이력: 2026.11.21 WCPS 신규 작성
 */
public record DirectoryDepartmentResponse(Long deptId, Long parentId, String deptCode, String deptNm,
        Integer deptLevel, Integer sortOrdr, List<DirectoryDepartmentResponse> children) {

    public static final String CHILDREN_KEY = "children";

    public DirectoryDepartmentResponse {
        children = List.copyOf(children);
    }

    public static DirectoryDepartmentResponse from(CamelHashMap row) {
        return new DirectoryDepartmentResponse(
                row.getLong("deptId"),
                row.getLong("parentId"),
                row.getString("deptCode"),
                row.getString("deptNm"),
                row.getInteger("deptLevel"),
                row.getInteger("sortOrdr"),
                row.getMapList(CHILDREN_KEY).stream().map(DirectoryDepartmentResponse::from).toList());
    }
}

/*
 * [코드 리뷰] 관리자 전용 부서 상세·감사 필드를 제외한 최소 조직도 응답이다.
 * [초보자 핵심 개념 2가지]
 * 1) record는 응답 값을 불변 데이터로 표현한다.
 * 2) children도 불변 복사해 응답 생성 이후 원본 목록의 변경을 차단한다.
 */
