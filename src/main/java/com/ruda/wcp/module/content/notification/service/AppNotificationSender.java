package com.ruda.wcp.module.content.notification.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.security.LoginUserResolver;
import com.ruda.wcp.module.content.notification.mapper.AppNotificationMapper;

import lombok.RequiredArgsConstructor;

/**
 * 앱 내 알림(알림함)에 1건을 적재한다. 결재·서비스 신청처럼 여러 업무가 함께 쓰므로 알림 모듈에 둔다.
 * 알림함 화면의 조회·읽음·수신 설정은 portal.inbox 가 담당한다.
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class AppNotificationSender {

    private static final String RECEIVER_PREFIX = "user:";

    private final AppNotificationMapper mapper;
    private final LoginUserResolver loginUser;

    /**
     * 메소드명 : notify
     * 하는 일  : 사용자에게 앱 내 알림 1건을 적재한다. 수신을 끈 분류면 적재하지 않는다.
     * @param linkPath 알림에서 이동할 앱 내부 경로(앱 내부 경로)
     * <pre>[사용처] ServiceRequestService.decide</pre>
     */
    @Transactional
    public void notify(Long receiverId, String category, String subject, String content, String linkPath) {
        notify(receiverId, category, subject, content, linkPath, loginUser.loginId());
    }

    /**
     * 메소드명 : notify
     * 하는 일  : 발신 주체를 지정해 알림을 적재한다. 로그인 사용자가 없는 배치에서 쓴다.
     * @param actor 감사 컬럼에 남길 발신 주체
     * <pre>[사용처] ProxyNotiService</pre>
     */
    @Transactional
    public void notify(Long receiverId, String category, String subject, String content, String linkPath, String actor) {
        if (mapper.countDisabled(receiverId, category) > 0) {
            return;
        }
        mapper.insertInbox(receiverId, RECEIVER_PREFIX + receiverId, category, subject, content, linkPath, actor);
    }
}
