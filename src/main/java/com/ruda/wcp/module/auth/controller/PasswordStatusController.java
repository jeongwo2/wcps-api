package com.ruda.wcp.module.auth.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.auth.service.PasswordStatusService;

import lombok.RequiredArgsConstructor;

/** 인증된 본인의 비밀번호 상태. */
@RestController
@RequestMapping("/api/auth/password")
@RequiredArgsConstructor
public class PasswordStatusController {
    private final PasswordStatusService service;

    @GetMapping("/status")
    public ResponseEntity<CommonResponse<PasswordStatusService.PasswordStatus>> status() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(service.getStatus()));
    }
}
