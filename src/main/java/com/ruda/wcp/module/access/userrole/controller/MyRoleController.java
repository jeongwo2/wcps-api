package com.ruda.wcp.module.access.userrole.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.access.userrole.service.MyRoleService;

import lombok.RequiredArgsConstructor;

/** 로그인 사용자의 직접 부여 권한 조회. */
@RestController
@RequestMapping("/api/amm/roles")
@Validated
@RequiredArgsConstructor
public class MyRoleController {
    private final MyRoleService service;

    @GetMapping("/my")
    public ResponseEntity<CommonResponse<MyRoleService.MyRoles>> myRoles(
            @RequestParam(name = "include_expired_days", defaultValue = "0") int includeExpiredDays) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(service.getMyRoles(includeExpiredDays)));
    }
}
