package com.ruda.wcp.module.mywork.dashboard.mapper;

import java.time.LocalDateTime;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.dashboard.mapper.DashboardMapper
 * 프로그램 목적: 역할별 대시보드 읽기 전용 집계를 실행한다.
 * 주요 기능 : 관리자·개발자 집계 / 코딩 순서 : 기간 바인딩 → XML 집계
 * 변경이력 : 2026.11.18 WCPS 최초작성
 * ============================================================================
 */
@Mapper // XML namespace와 메서드를 연결
public interface DashboardMapper {

    /**
     * 메소드명 : selectAdminSummary
     * 하는 일 : 전체 계정 및 오늘의 성공 로그인 사용자를 집계한다.
     * @param fromInclusive 한국 오늘 시작
     * @param toExclusive 한국 다음 날 시작
     * @return 관리자 집계 / 사용처: DashboardService
     */
    CamelHashMap selectAdminSummary(@Param("fromInclusive") LocalDateTime fromInclusive, @Param("toExclusive") LocalDateTime toExclusive);

    /**
     * 메소드명 : selectDeveloperSummary
     * 하는 일 : 시스템 오류와 WCP 배치의 마지막 실패 상태를 집계한다.
     * @param fromInclusive 한국 오늘 시작
     * @param toExclusive 한국 다음 날 시작
     * @return 개발자 집계 / 사용처: DashboardService
     */
    CamelHashMap selectDeveloperSummary(@Param("fromInclusive") LocalDateTime fromInclusive, @Param("toExclusive") LocalDateTime toExclusive);
}
/* 코드 리뷰: 조회만 수행한다. 핵심 개념: @Param은 XML 바인딩 이름, CamelHashMap은 집계 전용 결과 타입이다. */
