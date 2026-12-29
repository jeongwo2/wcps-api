package com.ruda.wcp.module.mywork.attendance.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.mywork.attendance.model.Attendance;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.attendance.mapper.AttendanceMapper
 * 프로그램 목적: 출퇴근 기록 SQL 연결 (SQL: resources/mapper/mywork/attendance/AttendanceMapper.xml)
 *  - 규칙      : 모든 조회·변경에 userId 조건을 넣어 본인 기록만 다룬다.
 *  - 사용처    : AttendanceService 만 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface AttendanceMapper {


    /** 본인의 특정 근무일 기록. 없으면 null. */
    Attendance findByDate(@Param("userId") Long userId, @Param("workDate") LocalDate workDate);

    /** 본인의 기간별 기록(근무일 순). */
    List<Attendance> list(@Param("userId") Long userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    long countRecords(@Param("userId") Long userId, @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    List<Attendance> listRecords(@Param("userId") Long userId, @Param("from") LocalDate from,
            @Param("to") LocalDate to, @Param("sort") String sort,
            @Param("size") int size, @Param("offset") long offset);

    /** 출근 등록. (user_id, work_date) 중복이면 DuplicateKeyException. */
    int insert(Attendance attendance);

    /** 퇴근 등록. 아직 퇴근하지 않은 본인 기록만 갱신하며, 영향 행이 0 이면 이미 퇴근했거나 기록이 없는 것이다. */
    int updateCheckOut(@Param("userId") Long userId, @Param("workDate") LocalDate workDate,
            @Param("checkOutAt") LocalDateTime checkOutAt, @Param("statusCode") String statusCode,
            @Param("loginId") String loginId, @Param("outIp") String outIp);
}
