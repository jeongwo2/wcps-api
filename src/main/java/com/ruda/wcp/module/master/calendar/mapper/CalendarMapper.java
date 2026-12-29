package com.ruda.wcp.module.master.calendar.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.master.calendar.dto.request.CalendarSearchRequest;
import com.ruda.wcp.module.master.calendar.model.BusinessCalendar;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.mapper.CalendarMapper
 * 프로그램 목적: 공휴일 SQL 연결 (SQL: resources/mapper/master/calendar/CalendarMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface CalendarMapper {
    Long lockCalendarSystem(@Param("sysId") Long sysId);

    BusinessCalendar findHolidayForUpdate(@Param("sysId") Long sysId, @Param("id") Long id);

    int insertScopedHoliday(@Param("sysId") Long sysId, @Param("row") BusinessCalendar row);

    int updateScopedHoliday(@Param("sysId") Long sysId, @Param("row") BusinessCalendar row);

    int deleteScopedHoliday(@Param("sysId") Long sysId, @Param("id") Long id);

    /**
     * 메소드명 : selectCalendarList
     * 하는 일  : Calendar 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] CalendarService 에서 호출
     * </pre>
     */
    List<BusinessCalendar> selectCalendarList(CalendarSearchRequest condition);

    /**
     * 메소드명 : countCalendarList
     * 하는 일  : Calendar 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] CalendarService 에서 호출
     * </pre>
     */
    long countCalendarList(CalendarSearchRequest condition);

    List<BusinessCalendar> selectCalendarPeriod(@Param("sysId") Long sysId,
            @Param("from") LocalDate from, @Param("to") LocalDate to);

    /**
     * 메소드명 : selectCalendar
     * 하는 일  : Calendar 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param calId SQL #{calId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] CalendarService 에서 호출
     * </pre>
     */
    Optional<BusinessCalendar> selectCalendar(@Param("calId") Long calId);

    /**
     * 메소드명 : insertCalendar
     * 하는 일  : Calendar 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param calendar SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] CalendarService 에서 호출
     * </pre>
     */
    int insertCalendar(BusinessCalendar calendar);

    /**
     * 메소드명 : updateCalendar
     * 하는 일  : Calendar 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param calendar SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] CalendarService 에서 호출
     * </pre>
     */
    int updateCalendar(BusinessCalendar calendar);

    /**
     * 메소드명 : deleteCalendar
     * 하는 일  : Calendar 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param calId SQL #{calId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] CalendarService 에서 호출
     * </pre>
     */
    int deleteCalendar(@Param("calId") Long calId);
}
