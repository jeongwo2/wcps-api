package com.ruda.wcp.module.adminportal.dashboard.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.dashboard.mapper.AdminHomeMapper
 * 프로그램 목적: 관리자 홈 KPI·이상 징후·변경 이력 조회 (읽기 전용). SQL 은 AdminHomeMapper.xml
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface AdminHomeMapper {

    /** 기간 안에 로그인에 성공한 사용자 수(중복 제거). */
    int countLoginUsers(@Param("from") LocalDateTime from, @Param("toExclusive") LocalDateTime toExclusive);

    /** 잠긴 계정 수(totalCount)와 그중 오늘 잠긴 수(todayCount). */
    CamelHashMap selectLockedSummary(@Param("todayStart") LocalDateTime todayStart);

    /** 최근에 잠긴 계정 목록. */
    List<CamelHashMap> selectLockedUsers(@Param("limit") int limit);

    /** 작업별 기간 안 마지막 실행이 FAILED 인 목록. */
    List<CamelHashMap> selectFailedBatches(@Param("from") LocalDateTime from, @Param("toExclusive") LocalDateTime toExclusive);

    /** 작업의 최근 실행 상태 코드(최신순). */
    List<String> selectRecentBatchStatuses(@Param("jobId") Long jobId, @Param("limit") int limit);

    /** 기간 안 실패한 연계 실행을 대상 시스템별로 묶은 목록. */
    List<CamelHashMap> selectIntegrationFailures(@Param("from") LocalDateTime from, @Param("toExclusive") LocalDateTime toExclusive);

    /** 조회 사유가 빈 개인정보 접근 이력을 조회자별로 묶은 목록. */
    List<CamelHashMap> selectPiiNoReason(@Param("from") LocalDateTime from, @Param("toExclusive") LocalDateTime toExclusive);

    /** 기간 안 사용자 권한 변경 건수. */
    int countAuthorityChanges(@Param("from") LocalDateTime from, @Param("toExclusive") LocalDateTime toExclusive);

    /** 사용 중인 WCP 보안 정책의 비밀번호 변경 주기(일). 정책이 없으면 null. */
    Integer selectPasswordChangeCycle();

    /** 비밀번호를 바꾼 때가 기간 안인 내부 계정 수. */
    int countPasswordChangedBetween(@Param("from") LocalDateTime from, @Param("toExclusive") LocalDateTime toExclusive);

    /** 게시 시작이 아직 오지 않은 공지 목록(가까운 순). */
    List<CamelHashMap> selectReservedNotices(@Param("now") LocalDateTime now, @Param("limit") int limit);

    /** 최근 변경 이력. */
    List<CamelHashMap> selectRecentChanges(@Param("limit") int limit);

    /** 오류코드별 건수와 마지막 발생 시각(최근 발생 순). */
    List<CamelHashMap> selectErrorSummaries(@Param("from") LocalDateTime from, @Param("limit") int limit);
}

/* ============================================================================
 * [코드 리뷰] 홈 전용 조회만 모았다. 처리 대기·최근 오류·로그인 건수는 AdminDashboardMapper 를 재사용한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) @Param: SQL 의 #{이름} 과 메서드 인자를 이어 준다.
 * 2) from 포함·toExclusive 미포함: 시각이 있는 컬럼을 날짜로 자를 때 하루의 마지막 순간이 빠지지 않는다.
 * ============================================================================
 */
