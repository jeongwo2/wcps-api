package com.ruda.wcp.module.portal.inbox.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.inbox.service.InboxService;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;
import jakarta.validation.constraints.Positive;

/** 공통 헤더가 사용하는 본인 미확인 알림 건수. */
@RestController
@RequestMapping("/api/com/notifications")
@Validated
@RequiredArgsConstructor
public class CommonNotificationController {
    private final InboxService service;

    @GetMapping
    public CommonResponse<InboxService.CommonList> list(@Valid @ModelAttribute CommonNotificationSearch condition) {
        return CommonResponse.ok(service.listCommon(condition));
    }

    @GetMapping("/unread-count")
    public CommonResponse<UnreadCount> unreadCount() {
        return CommonResponse.ok(new UnreadCount(service.unreadCount()));
    }

    @GetMapping("/{id}")
    public CommonResponse<PortalDtos.Notification> get(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.get(id));
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record UnreadCount(long unreadCnt) { }
}
