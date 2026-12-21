package com.ruda.wcp.module.content.participation.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;

@Mapper
public interface EventPortalMapper {
    List<Long> selectUserDeptIds(@Param("userId") Long userId, @Param("today") LocalDate today);
    List<CamelHashMap> selectEvents(@Param("userId") Long userId, @Param("keyword") String keyword,
            @Param("type") String type, @Param("month") String month);
    CamelHashMap selectEvent(@Param("eventId") Long eventId, @Param("userId") Long userId);
    CamelHashMap lockEvent(@Param("eventId") Long eventId);
    CamelHashMap selectMyApplication(@Param("eventId") Long eventId, @Param("userId") Long userId);
    int eligibleTargetCount(@Param("eventId") Long eventId, @Param("deptIds") List<Long> deptIds);
    int increaseCount(@Param("eventId") Long eventId, @Param("loginId") String loginId, @Param("now") LocalDateTime now);
    int decreaseCount(@Param("eventId") Long eventId, @Param("loginId") String loginId, @Param("now") LocalDateTime now);
    int countWaiting(@Param("eventId") Long eventId);
    Integer nextWaitNo(@Param("eventId") Long eventId);
    CamelHashMap firstWaiting(@Param("eventId") Long eventId);
    int promoteWaiting(@Param("applicationId") Long applicationId, @Param("now") LocalDateTime now);
    int insertApplication(@Param("row") CamelHashMap row);
    int reapplyApplication(@Param("row") CamelHashMap row);
    int editApplication(@Param("row") CamelHashMap row);
    int cancelApplication(@Param("eventId") Long eventId, @Param("userId") Long userId,
            @Param("reason") String reason, @Param("now") LocalDateTime now, @Param("loginId") String loginId);
    int insertSchedule(@Param("userId") Long userId, @Param("eventId") Long eventId,
            @Param("title") String title, @Param("date") LocalDate date, @Param("time") String time,
            @Param("loginId") String loginId);
    Long selectScheduleId(@Param("userId") Long userId, @Param("eventId") Long eventId);
    int linkSchedule(@Param("applicationId") Long applicationId, @Param("scheduleId") Long scheduleId);
    int deleteSchedule(@Param("userId") Long userId, @Param("scheduleId") Long scheduleId);
    List<CamelHashMap> selectFiles(@Param("fileGrpId") Long fileGrpId);
    int insertAudit(@Param("eventId") Long eventId, @Param("userId") Long userId,
            @Param("loginId") String loginId, @Param("action") String action);
}
