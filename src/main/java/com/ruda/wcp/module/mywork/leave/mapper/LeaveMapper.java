package com.ruda.wcp.module.mywork.leave.mapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.mywork.leave.model.LeaveRequest;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.leave.mapper.LeaveMapper
 * 프로그램 목적: 연차 잔여·휴가 신청 SQL 연결 (SQL: resources/mapper/mywork/leave/LeaveMapper.xml)
 *  - 규칙      : 본인 데이터 조회·변경에는 userId 조건을 넣는다. 관리자 처리(decide)만 신청 ID 로 접근한다.
 *  - 사용처    : LeaveService 만 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface LeaveMapper {


    /** 기간과 겹치는 휴일(법정·임시 공휴일)의 시작일·종료일 목록. 키: startDate, endDate. */
    List<CamelHashMap> selectHolidayRanges(@Param("start") LocalDate start, @Param("end") LocalDate end);

    /** 연차 잔여 행 등록. (user_id, leave_year) 중복이면 DuplicateKeyException(동시 생성은 UNIQUE 제약이 막는다). */
    int insertBalance(@Param("userId") Long userId, @Param("year") int year,
            @Param("totalDays") BigDecimal totalDays, @Param("loginId") String loginId);

    /** 연차 부여·사용 일수. 키: totalDays, usedDays. 없으면 null. */
    CamelHashMap findBalance(@Param("userId") Long userId, @Param("year") int year);

    /** 연차 잔여 행을 행 잠금(FOR UPDATE)으로 조회. 같은 사용자의 동시 신청·승인이 잔여일을 넘기지 않게 순서대로 처리한다. */
    CamelHashMap lockBalance(@Param("userId") Long userId, @Param("year") int year);

    /** 시작일이 기간(from~to) 안에 있는 승인 대기(REQUESTED) 신청의 일수 합계. */
    BigDecimal sumRequestedDays(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 기간이 겹치는 처리 전·승인된 신청 건수. */
    int countOverlap(@Param("userId") Long userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    /** 휴가 신청 등록 (생성된 PK 가 leaveReqId 에 채워진다). */
    int insertRequest(LeaveRequest request);

    /** 본인의 신청 목록(시작일이 기간 from~to 안, 최근 신청 순). */
    List<LeaveRequest> listMine(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** 본인 휴가 신청 1건. 다른 사용자의 ID는 조회되지 않는다. */
    LeaveRequest findMine(@Param("userId") Long userId, @Param("leaveReqId") Long leaveReqId);

    /** 처리 대기(REQUESTED) 신청 목록 — 관리자용. 신청자 이름을 포함한다. */
    List<LeaveRequest> listPending();

    /** 신청 1건을 행 잠금(FOR UPDATE)으로 조회. 취소·처리가 동시에 일어나는 것을 순서대로 처리한다. */
    LeaveRequest lockRequest(@Param("leaveReqId") Long leaveReqId);

    /** 본인 신청 취소. 허용 상태(REQUESTED 또는 시작 전 APPROVED)가 아니면 0. */
    int cancel(@Param("leaveReqId") Long leaveReqId, @Param("userId") Long userId,
            @Param("today") LocalDate today, @Param("loginId") String loginId);

    /** 관리자 처리(승인·반려). 처리 전(REQUESTED)이 아니면 0. */
    int decide(@Param("leaveReqId") Long leaveReqId, @Param("status") String status,
            @Param("comment") String comment, @Param("loginId") String loginId);

    /** 사용 일수를 늘린다. 부여 일수를 넘으면 0 (잔여 부족). */
    int increaseUsedDays(@Param("userId") Long userId, @Param("year") int year,
            @Param("days") BigDecimal days, @Param("loginId") String loginId);

    /** 사용 일수를 줄인다(승인된 휴가 취소 시 복원). */
    int decreaseUsedDays(@Param("userId") Long userId, @Param("year") int year,
            @Param("days") BigDecimal days, @Param("loginId") String loginId);

    /** 휴가 신청에 전자결재 문서를 연결한다. */
    int linkApproval(@Param("leaveReqId") Long leaveReqId, @Param("aprvDocId") Long aprvDocId);
}
