package com.ruda.wcp.module.content.notification;

/**
 * 알림 발송 채널 요청 검증용 허용값 정규식 상수. DTO 마다 같은 정규식을 복사하지 않고 이 상수를 사용한다.
 * 허용값을 바꿀 때 이 파일 한 곳만 수정하면 등록·검색·상태 변경 요청에 모두 반영된다.
 */
public final class NotificationPatterns {

    /** 알림 발송 채널 허용값 */
    public static final String CHANNEL = "^(EMAIL|SMS|PUSH)$";

    private NotificationPatterns() {
    }
}
