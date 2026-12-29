package com.ruda.wcp.module.auth.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.auth.service.MyLoginHistoryService;

import lombok.RequiredArgsConstructor;

/** 본인 접속 이력 조회. */
@RestController
@RequestMapping("/api/auth/login-histories")
@RequiredArgsConstructor
public class MyLoginHistoryController {
    private final MyLoginHistoryService service;

    @GetMapping
    public ResponseEntity<CommonResponse<MyLoginHistoryService.History>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String result,
            @RequestParam(defaultValue = "ALL") String zone,
            @RequestParam(name = "device_type", defaultValue = "ALL") String deviceType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "occurred_at,desc") String sort) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(service.list(from, to, result, zone, deviceType, page, size, sort)));
    }
}
