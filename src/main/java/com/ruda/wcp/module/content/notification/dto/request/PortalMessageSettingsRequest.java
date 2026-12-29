package com.ruda.wcp.module.content.notification.dto.request;

import java.util.Map;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/* 파일명: PortalMessageSettingsRequest.java
 * 목적: 알림 유형별 수신 채널(화면 알림·이메일) 설정을 받는다. 키는 서비스에서 허용 코드로 다시 검증한다.
 * 변경이력: 2026.12.23 알림함 운영 API 신규 작성.
 */
public record PortalMessageSettingsRequest(
        @NotNull @Size(max = 20) Map<String, Map<String, Boolean>> settings) {
}

/* [코드 리뷰] 유형 코드·채널명은 화이트리스트(서비스)로 걸러 임의 키 저장을 막는다.
 * [초보자 핵심 개념] 중첩 Map 은 {유형: {채널: 수신 여부}} 형태다.
 */
