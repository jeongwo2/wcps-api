package com.ruda.wcp.module.platform.approval.controller;

import java.time.LocalDate;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.platform.approval.service.ProxyService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.RequiredArgsConstructor;

/** 로그인 사용자의 대결 지정 및 수신 조회 API. 사용자 ID는 서비스에서 결정한다. */
@RestController
@RequestMapping("/api/portal/approvals/proxies")
@RequiredArgsConstructor
public class ProxyController {
    private final ProxyService service;

    @GetMapping("/current")
    public CommonResponse<Map<String, Object>> current() {
        return CommonResponse.ok(service.current());
    }

    @GetMapping
    public CommonResponse<Map<String, Object>> list(@RequestParam(defaultValue = "1Y") String period,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.ok(service.list(false, period, page, size));
    }

    @GetMapping("/received")
    public CommonResponse<Map<String, Object>> received(@RequestParam(defaultValue = "ACTIVE,SCHEDULED") String status,
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size) {
        return CommonResponse.ok(service.list(true, status, page, size));
    }

    @PostMapping("/check")
    public CommonResponse<Map<String, Object>> check(@RequestBody SaveRequest request) {
        return CommonResponse.ok(service.check(request.toInput()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<Map<String, Object>> create(@RequestBody SaveRequest request) {
        return CommonResponse.ok(service.save(null, request.toInput()));
    }

    @PutMapping("/{id}")
    public CommonResponse<Map<String, Object>> update(@PathVariable long id, @RequestBody SaveRequest request) {
        return CommonResponse.ok(service.save(id, request.toInput()));
    }

    @PostMapping("/{id}/end")
    public CommonResponse<Map<String, Object>> end(@PathVariable long id, @Valid @RequestBody EndRequest request) {
        return CommonResponse.ok(service.end(id, request.version()));
    }

    /** 예약 수정과 진행 중 수정에서 생략한 필드는 서비스가 처리한다. */
    public record SaveRequest(@JsonAlias("proxy_user_id") Long proxyUserId,
            @JsonAlias("from_date") LocalDate fromDate, @JsonAlias("to_date") LocalDate toDate,
            String reason, @JsonAlias("notify_yn") String notifyYn, Long version,
            @JsonAlias("proxy_id") Long proxyId) {
        ProxyService.Input toInput() {
            return new ProxyService.Input(proxyUserId, fromDate, toDate, reason, notifyYn, version, proxyId);
        }
    }

    public record EndRequest(@NotNull @PositiveOrZero Long version) { }
}
