package com.ruda.wcp.module.operation.log.dto.response;

import java.time.LocalDate;
import java.util.List;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.dto.response.UsageStatsResponse
 * 프로그램 목적: 시스템 사용현황 통계 응답. 일별 접속자·요청·오류와 요청 경로 이용 순위
 *  - 업무 설명: 접속자 = 그날 로그인에 성공한 서로 다른 사용자 수, 요청 = 요청 종료(END) 로그 수, 오류 = 오류(ERROR) 로그 수
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record UsageStatsResponse(List<Daily> daily, List<PathRank> topPaths) {

    public record Daily(LocalDate date, long visitors, long requests, long errors) {
    }

    public record PathRank(String path, long count) {
    }
}
