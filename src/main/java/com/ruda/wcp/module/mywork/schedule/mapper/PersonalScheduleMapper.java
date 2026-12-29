package com.ruda.wcp.module.mywork.schedule.mapper;

import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.module.mywork.schedule.model.PersonalSchedule;

/* 파일명: PersonalScheduleMapper.java
 * 목적: 개인 일정 SQL 연결. 순서: 서비스 → Mapper → XML.
 * 변경이력: 2026.11.18 신규 작성.
 */
@Mapper
public interface PersonalScheduleMapper {
    /**
     * 메소드명 : list
     * 하는 일  : list 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param start SQL #{start} 에 바인딩되는 값
     * @param end SQL #{end} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] AttendanceService, PersonalScheduleService 에서 호출
     * </pre>
     */
    List<PersonalSchedule> list(@Param("userId") Long userId, @Param("start") LocalDate start, @Param("end") LocalDate end);

    long countTodos(@Param("userId") Long userId, @Param("status") String status,
            @Param("dueFrom") LocalDate dueFrom, @Param("dueTo") LocalDate dueTo,
            @Param("keyword") String keyword);

    List<PersonalSchedule> listTodos(@Param("userId") Long userId, @Param("status") String status,
            @Param("dueFrom") LocalDate dueFrom, @Param("dueTo") LocalDate dueTo,
            @Param("keyword") String keyword, @Param("sort") String sort,
            @Param("size") int size, @Param("offset") long offset);
    /**
     * 메소드명 : find
     * 하는 일  : 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param id SQL #{id} 에 바인딩되는 값
     * @return PersonalSchedule
     * <pre>
     *  [사용처] PersonalScheduleService, SharedDocumentService 에서 호출
     * </pre>
     */
    PersonalSchedule find(@Param("userId") Long userId, @Param("id") Long id);
    /**
     * 메소드명 : insert
     * 하는 일  : 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param item SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] AttendanceService, BannerService, DevDocService 외 5곳 에서 호출
     * </pre>
     */
    int insert(PersonalSchedule item);
    /**
     * 메소드명 : toggle
     * 하는 일  : toggle 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param id SQL #{id} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] PersonalScheduleService 에서 호출
     * </pre>
     */
    int toggle(@Param("userId") Long userId, @Param("id") Long id, @Param("loginId") String loginId);
    /**
     * 메소드명 : move
     * 하는 일  : move 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param id SQL #{id} 에 바인딩되는 값
     * @param date SQL #{date} 에 바인딩되는 값
     * @param time SQL #{time} 에 바인딩되는 값
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] PersonalScheduleService 에서 호출
     * </pre>
     */
    int move(@Param("userId") Long userId, @Param("id") Long id, @Param("date") LocalDate date,
            @Param("time") String time, @Param("loginId") String loginId);
    int delete(@Param("userId") Long userId, @Param("id") Long id);
}

/* [코드 리뷰] 소유자 조건을 SQL에 전달한다.
 * [초보자 핵심 개념] Mapper는 XML SQL과 연결된다. Param은 SQL 파라미터 이름을 지정한다.
 */
