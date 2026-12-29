package com.ruda.wcp.module.content.notification.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.notification.dto.request.NotificationHistorySearchRequest;
import com.ruda.wcp.module.content.notification.dto.response.NotificationHistoryResponse;
import com.ruda.wcp.module.content.notification.service.NotificationDeliveryService;
import com.ruda.wcp.module.content.notification.service.NotificationDeliveryService.RetryResult;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/oam/notifications/deliveries")
@Validated
@RequiredArgsConstructor
public class NotificationDeliveryController {
    private final NotificationDeliveryService service;

    /** 알림 템플릿 관리의 발송 이력 탭에서 기존 이력을 조회한다. 접근 인가와 수신처 처리는 서비스에 위임한다. */
    @GetMapping
    public CommonResponse<PageResponse<NotificationHistoryResponse>> search(
            @Valid @ModelAttribute NotificationHistorySearchRequest query) {
        return CommonResponse.ok(service.search(query));
    }

    @GetMapping("/summary")
    public CommonResponse<List<CamelHashMap>> summary(@Valid @ModelAttribute NotificationHistorySearchRequest query) {
        return CommonResponse.ok(service.summary(query));
    }

    @GetMapping("/{id}")
    public CommonResponse<NotificationHistoryResponse> detail(@PathVariable @Positive long id) {
        return CommonResponse.ok(service.detail(id));
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<CommonResponse<RetryResult>> retry(@PathVariable @Positive long id,
            @Valid @RequestBody RetryReason request) {
        return ResponseEntity.accepted().body(CommonResponse.ok(service.retry(List.of(id), request.reason())));
    }

    @PostMapping("/retry")
    public ResponseEntity<CommonResponse<RetryResult>> retryAll(@Valid @RequestBody BulkRetry request) {
        return ResponseEntity.accepted().body(CommonResponse.ok(service.retry(request.ids(), request.reason())));
    }

    public record RetryReason(@NotBlank @Size(min = 5, max = 300) String reason) {}

    public record BulkRetry(@NotNull @Size(min = 1, max = 100) List<@NotNull @Positive Long> ids,
            @NotBlank @Size(min = 5, max = 300) String reason) {}
}
