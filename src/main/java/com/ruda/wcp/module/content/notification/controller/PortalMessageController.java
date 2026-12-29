package com.ruda.wcp.module.content.notification.controller;

import java.util.List;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.content.notification.dto.request.PortalMessageIdsRequest;
import com.ruda.wcp.module.content.notification.dto.request.PortalMessageSettingsRequest;
import com.ruda.wcp.module.content.notification.dto.response.PortalMessageResponse;
import com.ruda.wcp.module.content.notification.service.PortalMessageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;

/* 파일명: PortalMessageController.java
 * 목적: 사용자 포털 알림함(CMN_MSG_BOX) HTTP 요청을 서비스에 전달한다.
 * 주요 기능: 목록 조회, 읽음 처리, 삭제, 수신 설정 조회·저장. 순서: 검증 → 서비스 → 공통 응답.
 * 변경이력: 2026.12.23 알림함 운영 API 신규 작성.
 */
@RestController // JSON API
@RequestMapping("/api/portal/messages")
@Validated
@RequiredArgsConstructor
public class PortalMessageController {
    private final PortalMessageService service;

    /** 본인 알림 목록. type 은 선택(결재·공지 등), unread_only=true 면 읽지 않은 알림만. */
    @GetMapping
    public CommonResponse<List<PortalMessageResponse>> list(
            @RequestParam(required = false, defaultValue = "") @Pattern(regexp = "^$|[A-Z_]{1,20}") String type,
            @RequestParam(name = "unread_only", defaultValue = "false") boolean unreadOnly) {
        return CommonResponse.ok(service.list(type, unreadOnly));
    }

    /** 선택한 알림을 읽음 처리한다. */
    @PostMapping("/read")
    public CommonResponse<Void> markRead(@Valid @RequestBody PortalMessageIdsRequest request) {
        service.markRead(request.ids());
        return CommonResponse.ok();
    }

    /** 선택한 알림을 삭제한다. */
    @PostMapping("/delete")
    public CommonResponse<Void> delete(@Valid @RequestBody PortalMessageIdsRequest request) {
        service.delete(request.ids());
        return CommonResponse.ok();
    }

    /** 유형별 수신 설정 조회. */
    @GetMapping("/settings")
    public CommonResponse<Map<String, Map<String, Boolean>>> settings() {
        return CommonResponse.ok(service.getSettings());
    }

    /** 유형별 수신 설정 저장. */
    @PutMapping("/settings")
    public CommonResponse<Void> saveSettings(@Valid @RequestBody PortalMessageSettingsRequest request) {
        service.saveSettings(request.settings());
        return CommonResponse.ok();
    }
}

/* [코드 리뷰] 읽음·삭제를 POST 로 둔 것은 DELETE 본문 미지원 프록시를 피하기 위해서다. CSRF 는 공통 설정을 따른다.
 * [초보자 핵심 개념] @Valid 는 요청 본문 검증, @Pattern 은 쿼리 파라미터 검증이다.
 */
