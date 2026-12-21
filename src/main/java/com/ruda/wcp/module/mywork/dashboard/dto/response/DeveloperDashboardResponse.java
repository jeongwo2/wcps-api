package com.ruda.wcp.module.mywork.dashboard.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.dashboard.dto.response.DeveloperDashboardResponse
 * 프로그램 목적: 개발자 대시보드에 오류·배치 집계만 전달한다.
 * 주요 기능 : 오늘 오류·미조치 오류·마지막 실패 배치 / 코딩 순서 : 집계 결과 → DTO
 * 변경이력 : 2026.11.18 WCPS 최초작성
 * ============================================================================
 */
public record DeveloperDashboardResponse(long todayErrors, long openErrors, long failedBatches) {

    /**
     * 메소드명 : from
     * 하는 일 : 집계 SQL 결과를 응답으로 변환한다.
     * @param row COUNT 집계 결과
     * @return 개발자 집계 / 사용처: DashboardService
     */
    public static DeveloperDashboardResponse from(CamelHashMap row) {
        return new DeveloperDashboardResponse(row.getLong("todayErrors"), row.getLong("openErrors"), row.getLong("failedBatches"));
    }
}
/* 코드 리뷰: 오류 상세·연계 가상값은 노출하지 않는다. 핵심 개념: record는 불변 응답, long은 누적 건수의 정수 범위를 확보한다. */
