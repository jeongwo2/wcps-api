package com.ruda.wcp.module.mywork.dashboard.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.dashboard.dto.response.AdminDashboardResponse
 * 프로그램 목적: 관리자 대시보드에 개인정보 없이 계정·접속 집계만 전달한다.
 * 주요 기능 : 계정 전체·활성·잠금·오늘 접속자 수 / 코딩 순서 : 집계 결과 → DTO
 * 변경이력 : 2026.11.18 WCPS 최초작성
 * ============================================================================
 */
public record AdminDashboardResponse(long totalUsers, long activeUsers, long lockedUsers, long todayUniqueUsers) {

    /**
     * 메소드명 : from
     * 하는 일 : 집계 SQL 결과를 응답으로 변환한다.
     * @param row COUNT 집계 결과
     * @return 관리자 집계 / 사용처: DashboardService
     */
    public static AdminDashboardResponse from(CamelHashMap row) {
        return new AdminDashboardResponse(row.getLong("totalUsers"), row.getLong("activeUsers"),
                row.getLong("lockedUsers"), row.getLong("todayUniqueUsers"));
    }
}
/* 코드 리뷰: COUNT 결과만 노출한다. 핵심 개념: record는 불변 응답, CamelHashMap은 SQL 별칭을 camelCase로 변환한다. */
