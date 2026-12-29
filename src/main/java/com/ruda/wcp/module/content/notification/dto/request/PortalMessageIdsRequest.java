package com.ruda.wcp.module.content.notification.dto.request;

import java.util.List;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/* 파일명: PortalMessageIdsRequest.java
 * 목적: 알림함의 읽음·삭제 대상 ID 목록을 받는다. 소유자·상태는 요청에서 받지 않는다.
 * 변경이력: 2026.12.23 알림함 운영 API 신규 작성.
 */
public record PortalMessageIdsRequest(
        @NotEmpty @Size(max = 200) List<@Positive Long> ids) {
}

/* [코드 리뷰] 한 번에 200건까지만 받아 IN 절 크기를 제한한다.
 * [초보자 핵심 개념] List 요소에도 @Positive 를 붙이면 각 값이 검증된다.
 */
