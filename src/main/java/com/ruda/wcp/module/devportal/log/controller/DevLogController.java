package com.ruda.wcp.module.devportal.log.controller;

import com.ruda.wcp.module.devportal.log.dto.DevLogQuery;
import com.ruda.wcp.module.devportal.log.service.DevLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/** 인터페이스 명세의 이력 탭에서 사용하는 로그 조회 API다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dev/logs")
public class DevLogController {
    private final DevLogService service;

    @GetMapping
    public CommonResponse<DevPage<DevLogService.Row>> page(@Valid DevLogQuery condition) {
        return CommonResponse.ok(service.page(condition));
    }

    @GetMapping("/summary")
    public CommonResponse<DevLogService.Summary> summary(@Valid DevLogQuery condition) {
        return CommonResponse.ok(service.summary(condition));
    }

    @GetMapping("/trace/{traceId}")
    public CommonResponse<DevLogService.Trace> trace(@PathVariable @Pattern(regexp = DevLogQuery.TRACE) String traceId,
            @RequestParam(required = false) @Pattern(regexp = "DEV|STG") String env) {
        return CommonResponse.ok(service.trace(traceId, env));
    }

    @GetMapping("/{kind}/{id}")
    public CommonResponse<DevLogService.Detail> detail(@PathVariable DevLogQuery.Kind kind, @PathVariable @Positive long id,
            @RequestParam(required = false) @Pattern(regexp = "DEV|STG") String env) {
        return CommonResponse.ok(service.detail(kind, id, env));
    }
}
