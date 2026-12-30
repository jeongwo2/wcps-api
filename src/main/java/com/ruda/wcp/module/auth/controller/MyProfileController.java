package com.ruda.wcp.module.auth.controller;

import com.ruda.wcp.module.auth.service.MyProfileService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.util.WebRequestUtils;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** 로그인 사용자의 프로필 조회. */
@RestController
@RequestMapping("/api/portal/me/profile")
@RequiredArgsConstructor
public class MyProfileController {
    private final MyProfileService service;

    @GetMapping
    public ResponseEntity<CommonResponse<MyProfileService.Profile>> getMyProfile(HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(service.getMyProfile(WebRequestUtils.getClientIp(request))));
    }
}
