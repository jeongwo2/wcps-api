package com.ruda.wcp.module.content.notification.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/** 앱 내 알림 적재 SQL 연결 (SQL: resources/mapper/content/notification/AppNotificationMapper.xml). */
@Mapper // MyBatis Mapper 등록
public interface AppNotificationMapper {

    /** 해당 분류의 수신을 끈(N) 설정이 있으면 1. */
    int countDisabled(@Param("userId") Long userId, @Param("category") String category);

    /** 업무 이벤트가 사용자에게 보내는 앱 내 알림 1건 적재. */
    int insertInbox(@Param("userId") Long userId, @Param("receiverAddr") String receiverAddr,
            @Param("category") String category, @Param("subject") String subject, @Param("content") String content,
            @Param("linkPath") String linkPath, @Param("loginId") String loginId);
}
