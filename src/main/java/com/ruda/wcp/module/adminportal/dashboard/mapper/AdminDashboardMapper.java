package com.ruda.wcp.module.adminportal.dashboard.mapper;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.dashboard.mapper.AdminDashboardMapper
 * 프로그램 목적: 관리자 홈·통계 대시보드·메뉴 노출 미리보기 집계 SQL 연결 (SQL: resources/mapper/adminportal/dashboard/AdminDashboardMapper.xml)
 *  - 규칙      : 읽기 전용 집계만 한다. 기간은 from(포함) ~ toExclusive(미포함). 개인정보 컬럼은 조회하지 않는다.
 *  - 사용처    : AdminDashboardService 만 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface AdminDashboardMapper {

    /** 처리 대기 건수. 키: leaveRequests, standardRequests, inquiries, failedBatches. */
    CamelHashMap countPending();

    /** 기간 내 로그인 성공 건수. */
    int countLoginsOn(@Param("from") LocalDate from, @Param("toExclusive") LocalDate toExclusive);

    /** 최근 오류 로그 요약(최신순). 키: sysLogId, traceId, reqUrl, httpMethod, httpStatus, errorCode, processStatusCode, createdAt. */
    List<CamelHashMap> selectRecentErrors(@Param("limit") int limit);

    /** 일별 로그인 성공·실패. 키: statDate, successCount, failCount. */
    List<CamelHashMap> selectLoginDaily(@Param("from") LocalDate from, @Param("toExclusive") LocalDate toExclusive);

    /** 일별 게시글 등록 건수. 키: statDate, totalCount. */
    List<CamelHashMap> selectPostDaily(@Param("from") LocalDate from, @Param("toExclusive") LocalDate toExclusive);

    /** 결재 문서 상태별 건수. 키: statKey, totalCount. */
    List<CamelHashMap> selectApprovalByStatus(@Param("from") LocalDate from, @Param("toExclusive") LocalDate toExclusive);

    /** 근태 상태별 건수. 키: statKey, totalCount. */
    List<CamelHashMap> selectAttendanceByStatus(@Param("from") LocalDate from, @Param("toExclusive") LocalDate toExclusive);

    /** 알림 발송 상태별 건수. 키: statKey, totalCount. */
    List<CamelHashMap> selectNotificationByStatus(@Param("from") LocalDate from, @Param("toExclusive") LocalDate toExclusive);

    /** 휴가 신청 상태별 건수. 키: statKey, totalCount. */
    List<CamelHashMap> selectLeaveByStatus(@Param("from") LocalDate from, @Param("toExclusive") LocalDate toExclusive);

    /** 사용자 PK → 로그인 ID(사용 중인 계정만). 없으면 null. */
    String findLoginIdByUserId(@Param("userId") Long userId);
}
