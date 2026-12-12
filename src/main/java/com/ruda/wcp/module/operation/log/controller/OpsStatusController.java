package com.ruda.wcp.module.operation.log.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.operation.log.dto.response.OpsStatusResponse;
import com.ruda.wcp.module.operation.log.service.OpsStatusService;
import lombok.RequiredArgsConstructor;

/** 운영 현황·오류 상세 전용. 기존 로그 목록·상태 변경 API의 계약은 유지한다. */
@Slf4j
@RestController
@RequestMapping("/api/operation")
@Validated
@RequiredArgsConstructor
public class OpsStatusController {
    private final OpsStatusService service;
    @GetMapping("/status")
    public CommonResponse<OpsStatusResponse> status() {
        log.info("[Controller] OpsStatusController.status request"); return CommonResponse.ok(service.snapshot()); }
    @GetMapping("/error-logs/{id}")
    public CommonResponse<OpsStatusResponse.Detail> detail(@PathVariable @Positive long id) {
        log.info("[Controller] OpsStatusController.detail request"); return CommonResponse.ok(service.detail(id)); }
    @PatchMapping("/error-logs/{id}/action")
    public CommonResponse<OpsStatusResponse.Detail> save(@PathVariable @Positive long id, @Valid @RequestBody OpsStatusResponse.Action action) {
        log.info("[Controller] OpsStatusController.save request");
        return CommonResponse.ok(service.save(id, action));
    }
}
