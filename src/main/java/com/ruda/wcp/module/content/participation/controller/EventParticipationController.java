package com.ruda.wcp.module.content.participation.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.content.participation.dto.EventDtos;
import com.ruda.wcp.module.content.participation.service.EventPortalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

@Tag(name = "행사·이벤트(포털)")
@RestController
@RequestMapping("/api/portal/events")
@RequiredArgsConstructor
public class EventParticipationController {
    private final EventPortalService service;

    @Operation(summary = "행사 목록")
    @GetMapping
    public CommonResponse<EventDtos.PageData> list(
            @RequestParam(defaultValue = "OPEN") String tab,
            @RequestParam(name = "event_type_code", required = false) String type,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "APPLY_TO_ASC") String sort) {
        return CommonResponse.ok(service.list(tab, type, month, keyword, page, size, sort));
    }

    @Operation(summary = "행사 탭별 요약")
    @GetMapping("/summary")
    public CommonResponse<EventDtos.Summary> summary(
            @RequestParam(name = "event_type_code", required = false) String type,
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String keyword) {
        return CommonResponse.ok(service.summary(type, month, keyword));
    }

    @Operation(summary = "행사 상세와 내 신청")
    @GetMapping("/{id}")
    public CommonResponse<EventDtos.Detail> detail(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.detail(id));
    }

    @Operation(summary = "행사 신청")
    @PostMapping("/{id}/participation")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<EventDtos.ApplyResult> apply(@PathVariable @Positive Long id,
            @Valid @RequestBody EventDtos.ApplyRequest request) {
        return CommonResponse.ok(service.apply(id, request));
    }

    @Operation(summary = "행사 신청 내용 변경")
    @PatchMapping("/{id}/participation")
    public CommonResponse<EventDtos.EditResult> edit(@PathVariable @Positive Long id,
            @Valid @RequestBody EventDtos.EditRequest request) {
        return CommonResponse.ok(service.edit(id, request));
    }

    @Operation(summary = "행사 신청 취소")
    @DeleteMapping("/{id}/participation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable @Positive Long id,
            @RequestParam(name = "cancel_reason_code", required = false) @Size(max = 30) String reason) {
        service.cancel(id, reason);
    }
}
