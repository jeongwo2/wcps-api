package com.ruda.wcp.module.mywork.meeting.mapper;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.mywork.meeting.model.MeetingReservation;

/** 회의실 예약 SQL 연결 (SQL: resources/mapper/mywork/meeting/MeetingReservationMapper.xml). 순서: 서비스 → Mapper → XML. */
@Mapper
public interface MeetingReservationMapper {
    /** 로그인 사용자의 PK 와 소속 부서(직원 소속 우선). */
    Optional<CamelHashMap> selectUser(@Param("loginId") String loginId);

    List<CamelHashMap> selectRooms();

    /** 예약 등록·수정 동안 같은 회의실의 동시 예약을 직렬화하려고 회의실 행을 잠근다. */
    Optional<CamelHashMap> lockRoom(@Param("roomId") Long roomId);

    List<CamelHashMap> selectReservationsByDate(@Param("date") LocalDate date);

    List<CamelHashMap> selectMine(@Param("userId") Long userId, @Param("today") LocalDate today, @Param("view") String view);

    Optional<CamelHashMap> selectOne(@Param("rsvId") Long rsvId);

    int countOverlap(@Param("roomId") Long roomId, @Param("date") LocalDate date, @Param("startHm") String startHm,
            @Param("endHm") String endHm, @Param("excludeId") Long excludeId);

    /** 같은 정확한 시간대의 취소 건(UNIQUE 충돌 방지용)을 지운다. */
    int deleteCanceledSlot(@Param("roomId") Long roomId, @Param("date") LocalDate date, @Param("startHm") String startHm,
            @Param("endHm") String endHm, @Param("excludeId") Long excludeId);

    int insert(MeetingReservation reservation);

    int update(MeetingReservation reservation);

    int cancel(@Param("rsvId") Long rsvId, @Param("userId") Long userId, @Param("loginId") String loginId);

    List<CamelHashMap> searchAttendees(@Param("keyword") String keyword, @Param("excludeUserId") Long excludeUserId);

    int countActiveUsers(@Param("userIds") List<Long> userIds);

    int insertSchedule(@Param("userId") Long userId, @Param("title") String title, @Param("date") LocalDate date,
            @Param("time") String time, @Param("memo") String memo, @Param("rsvId") Long rsvId, @Param("loginId") String loginId);

    int updateSchedule(@Param("userId") Long userId, @Param("title") String title, @Param("date") LocalDate date,
            @Param("time") String time, @Param("memo") String memo, @Param("rsvId") Long rsvId, @Param("loginId") String loginId);

    int deleteSchedule(@Param("userId") Long userId, @Param("rsvId") Long rsvId);
}
