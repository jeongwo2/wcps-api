package com.ruda.wcp.module.portal.home.mapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 포털 홈·업무 대시보드·내 신청 이력·통합검색 조회 Mapper (SQL: mapper/portal/home/PortalMapper.xml).
 * 모두 조회 전용이다. 개인 정보는 사용자 ID 조건으로, 홈 공지는 게시 조건으로 조회한다.
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface PortalMapper {

    // ----- 포털 홈 · 업무 대시보드 -----
    List<CamelHashMap> selectPinnedNotices(@Param("limit") int limit);

    /**
     * 메소드명 : countWaitingApprovals
     * 하는 일  : Waiting Approvals 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param approverId SQL #{approverId} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] PortalHomeService 에서 호출
     * </pre>
     */
    long countWaitingApprovals(@Param("approverId") Long approverId);

    /**
     * 메소드명 : selectWaitingApprovals
     * 하는 일  : Waiting Approvals 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param approverId SQL #{approverId} 에 바인딩되는 값
     * @param limit SQL #{limit} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalHomeService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectWaitingApprovals(@Param("approverId") Long approverId, @Param("limit") int limit);

    /**
     * 메소드명 : selectTodaySchedules
     * 하는 일  : Today Schedules 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param today SQL #{today} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalHomeService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectTodaySchedules(@Param("userId") Long userId, @Param("today") LocalDate today);

    /**
     * 메소드명 : countUnreadNotifications
     * 하는 일  : Unread Notifications 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] PortalHomeService 에서 호출
     * </pre>
     */
    long countUnreadNotifications(@Param("userId") Long userId);

    /**
     * 메소드명 : countApprovalsByStatus
     * 하는 일  : Approvals By Status 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalHomeService 에서 호출
     * </pre>
     */
    List<CamelHashMap> countApprovalsByStatus(@Param("userId") Long userId);

    /**
     * 메소드명 : countLeavesByStatus
     * 하는 일  : Leaves By Status 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalHomeService 에서 호출
     * </pre>
     */
    List<CamelHashMap> countLeavesByStatus(@Param("userId") Long userId);

    /**
     * 메소드명 : countServicesByStatus
     * 하는 일  : Services By Status 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalHomeService 에서 호출
     * </pre>
     */
    List<CamelHashMap> countServicesByStatus(@Param("userId") Long userId);

    // ----- 내 신청 이력 -----
    long countMyRequests(@Param("userId") Long userId, @Param("kind") String kind, @Param("status") String status);

    /**
     * 메소드명 : selectMyRequests
     * 하는 일  : My Requests 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param kind SQL #{kind} 에 바인딩되는 값
     * @param status SQL #{status} 에 바인딩되는 값
     * @param size SQL #{size} 에 바인딩되는 값
     * @param offset SQL #{offset} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] PortalHomeService.listMyRequests
     * </pre>
     */
    List<CamelHashMap> selectMyRequests(@Param("userId") Long userId, @Param("kind") String kind,
            @Param("status") String status, @Param("size") int size, @Param("offset") long offset);

    long countApplications(@Param("userId") Long userId, @Param("kinds") List<String> kinds,
            @Param("status") String status, @Param("keyword") String keyword,
            @Param("fromAt") LocalDateTime fromAt, @Param("toAt") LocalDateTime toAt);

    List<CamelHashMap> selectApplicationSummaryCounts(@Param("userId") Long userId,
            @Param("kinds") List<String> kinds, @Param("status") String status,
            @Param("keyword") String keyword,
            @Param("fromAt") LocalDateTime fromAt, @Param("toAt") LocalDateTime toAt);

    List<CamelHashMap> selectApplications(@Param("userId") Long userId, @Param("kinds") List<String> kinds,
            @Param("status") String status, @Param("keyword") String keyword,
            @Param("fromAt") LocalDateTime fromAt, @Param("toAt") LocalDateTime toAt,
            @Param("sort") String sort, @Param("size") int size, @Param("offset") long offset);

    // ----- 통합검색 -----
    long countSearch(@Param("userId") Long userId, @Param("today") LocalDate today, @Param("keyword") String keyword,
            @Param("type") String type, @Param("fromAt") LocalDateTime fromAt, @Param("toAt") LocalDateTime toAt);

    List<CamelHashMap> selectSearch(@Param("userId") Long userId, @Param("today") LocalDate today,
            @Param("keyword") String keyword, @Param("type") String type, @Param("fromAt") LocalDateTime fromAt,
            @Param("toAt") LocalDateTime toAt, @Param("size") int size, @Param("offset") long offset);
}
