package com.ruda.wcp.module.access.menuauth.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.auth.dto.response.AuthMenuItem;
import com.ruda.wcp.module.auth.service.AuthService;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;

/** 인증 프로필과 같은 서버 메뉴 권한 계산 결과를 본인 메뉴 경로로 제공한다. */
@RestController
@RequestMapping("/api/amm/menus")
@RequiredArgsConstructor
public class MyMenuController {
    private final AuthService authService;
    private final CurrentUserProvider currentUserProvider;

    @GetMapping("/my")
    public ResponseEntity<CommonResponse<List<AuthMenuItem>>> myMenus() {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(authService.currentProfile(currentUserProvider.getLoginId()).menuItems()));
    }
}
