package com.ruda.wcp.module.system.userleave.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.userleave.dto.request.LeaveSearchRequest;
import com.ruda.wcp.module.system.userleave.model.UserLeave;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.mapper.UserLeaveMapper
 * 프로그램 목적: 휴직·퇴사 SQL 연결 (SQL: resources/mapper/system/userleave/UserLeaveMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface UserLeaveMapper {

    /**
     * 메소드명 : selectLeaveList
     * 하는 일  : Leave 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] UserLeaveService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectLeaveList(LeaveSearchRequest condition);

    /**
     * 메소드명 : countLeaveList
     * 하는 일  : Leave 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] UserLeaveService 에서 호출
     * </pre>
     */
    long countLeaveList(LeaveSearchRequest condition);

    /**
     * 메소드명 : selectLeave
     * 하는 일  : Leave 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param leaveId SQL #{leaveId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] UserLeaveService 에서 호출
     * </pre>
     */
    Optional<CamelHashMap> selectLeave(@Param("leaveId") Long leaveId);

    /**
     * 메소드명 : selectLeaveModel
     * 하는 일  : Leave Model 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param leaveId SQL #{leaveId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] UserLeaveService 에서 호출
     * </pre>
     */
    Optional<UserLeave> selectLeaveModel(@Param("leaveId") Long leaveId);

    /** 로그인 ID 로 사원 상태 조회 (userId, userNm, statusCode, useYn) */
    Optional<CamelHashMap> selectUserByLoginId(@Param("loginId") String loginId);

    /** 사원 ID 로 현재 상태 조회 (userId, statusCode, useYn) */
    Optional<CamelHashMap> selectUserState(@Param("userId") Long userId);

    /**
     * 메소드명 : countPendingByUser
     * 하는 일  : Pending By User 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] UserLeaveService 에서 호출
     * </pre>
     */
    long countPendingByUser(@Param("userId") Long userId);

    /**
     * 메소드명 : insertLeave
     * 하는 일  : Leave 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param leave SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] UserLeaveService 에서 호출
     * </pre>
     */
    int insertLeave(UserLeave leave);

    /** 신청(REQUESTED) 상태일 때만 처리 상태로 바꾼다. 영향 행 0 이면 이미 처리된 건이다. */
    int updateLeaveDecision(@Param("leaveId") Long leaveId, @Param("fromStatus") String fromStatus,
            @Param("toStatus") String toStatus, @Param("loginId") String loginId);

    int updateUserEmploymentStatus(@Param("userId") Long userId, @Param("statusCode") String statusCode,
            @Param("useYn") String useYn, @Param("loginId") String loginId);

    /** 연결된 직원(tb_employee)의 재직 상태 반영. 직원 아닌 사용자는 대상이 없어 0 건. */
    int updateEmployeeEmploymentStatus(@Param("userId") Long userId, @Param("statusCode") String statusCode,
            @Param("loginId") String loginId);
}
