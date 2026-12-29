package com.ruda.wcp.module.system.organization.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 파일명: DirectoryEmployeeResponse
 * 프로그램 목적: 임직원 찾기에 필요한 공개 업무 연락처만 반환한다.
 * 주요 기능: 이름·부서·직급·직책 응답 변환
 * 코딩 순서: 디렉터리 SQL 결과 → 최소 응답 DTO
 * 변경이력: 2026.11.21 WCPS 신규 작성
 */
public record DirectoryEmployeeResponse(String employeeNm, String deptNm, String positionNm,
        String dutyNm) {

    public static DirectoryEmployeeResponse from(CamelHashMap row) {
        return new DirectoryEmployeeResponse(
                row.getString("employeeNm"),
                row.getString("deptNm"),
                row.getString("positionNm"),
                row.getString("dutyNm"));
    }
}

/*
 * [코드 리뷰] 로그인 ID·사번·휴대전화·이메일·계정 상태 없이 업무상 공개 연락처만 응답한다.
 * [초보자 핵심 개념 2가지]
 * 1) 응답 전용 DTO는 SQL 결과 중 필요한 항목만 외부 API에 노출한다.
 * 2) 개인 연락처는 공개 디렉터리 응답에 포함하지 않는다.
 */
