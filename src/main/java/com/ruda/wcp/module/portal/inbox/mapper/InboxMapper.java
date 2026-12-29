package com.ruda.wcp.module.portal.inbox.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 알림함(tb_ntcn_his 의 PUSH 행)과 알림 설정(tb_user_ntcn_setting) SQL Mapper (SQL: mapper/portal/inbox/InboxMapper.xml).
 * 이름이 content.notification.mapper.NotificationMapper 와 겹치지 않도록 Inbox 로 지었다.
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface InboxMapper {

    /**
     * 메소드명 : countInbox
     * 하는 일  : Inbox 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param unread SQL #{unread} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] InboxService 에서 호출
     * </pre>
     */
    long countInbox(@Param("userId") Long userId, @Param("unread") boolean unread);

    /**
     * 메소드명 : selectInbox
     * 하는 일  : Inbox 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param userId SQL #{userId} 에 바인딩되는 값
     * @param unread SQL #{unread} 에 바인딩되는 값
     * @param size SQL #{size} 에 바인딩되는 값
     * @param offset SQL #{offset} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] InboxService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectInbox(@Param("userId") Long userId, @Param("unread") boolean unread,
            @Param("size") int size, @Param("offset") long offset);

    long countCommonInbox(@Param("userId") Long userId, @Param("unread") boolean unread,
            @Param("filter") CamelHashMap filter);

    List<CamelHashMap> selectCommonInbox(@Param("userId") Long userId, @Param("unread") boolean unread,
            @Param("filter") CamelHashMap filter);

    CamelHashMap selectInboxItem(@Param("userId") Long userId, @Param("id") Long id,
            @Param("unread") boolean unread);

    int markRead(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    int markAllRead(@Param("userId") Long userId);

    List<CamelHashMap> selectSettings(@Param("userId") Long userId);

    int updateSetting(@Param("userId") Long userId, @Param("category") String category, @Param("useYn") String useYn,
            @Param("loginId") String loginId);

    int insertSetting(@Param("userId") Long userId, @Param("category") String category, @Param("useYn") String useYn,
            @Param("loginId") String loginId);

    /** 해당 분류의 수신을 끈(N) 설정이 있으면 1. */
    int countDisabled(@Param("userId") Long userId, @Param("category") String category);

    /** 업무 이벤트가 사용자에게 보내는 앱 내 알림 1건 적재. */
    int insertInbox(@Param("userId") Long userId, @Param("receiverAddr") String receiverAddr,
            @Param("category") String category, @Param("subject") String subject, @Param("content") String content,
            @Param("linkPath") String linkPath, @Param("loginId") String loginId);
}
