package com.ruda.wcp.module.content.notification.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;

/* 파일명: PortalMessageResponse.java
 * 목적: 알림함 목록 한 건의 응답. 수신자 주소·발송 오류 등 내부 값은 내보내지 않는다.
 * 변경이력: 2026.12.23 알림함 운영 API 신규 작성.
 */
public record PortalMessageResponse(Long id, String type, String title, String body, boolean read, String at) {
    /** 조회 결과(Map)를 화면 응답으로 변환한다. 분류가 없는 알림은 시스템 알림으로 표시한다. */
    public static PortalMessageResponse from(CamelHashMap row) {
        String type = row.getString("categoryCode");
        return new PortalMessageResponse(row.getLong("ntcnHisId"), type == null || type.isBlank() ? "SYSTEM" : type,
                row.getString("subject") == null ? "" : row.getString("subject"),
                row.getString("body") == null ? "" : row.getString("body"),
                row.getString("readAt") != null, DateTimeUtils.format(row.getLocalDateTime("receivedAt"), "yyyy-MM-dd HH:mm"));
    }
}

/* [코드 리뷰] read 는 read_at 존재 여부로 판정한다.
 * [초보자 핵심 개념] record 는 불변 응답 객체다. 화면에 필요한 값만 담는다.
 */
