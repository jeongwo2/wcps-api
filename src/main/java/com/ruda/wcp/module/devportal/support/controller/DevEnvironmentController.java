package com.ruda.wcp.module.devportal.support.controller;

import com.ruda.wcp.module.devportal.support.service.DevEnvironment;
import com.ruda.wcp.module.devportal.support.service.DeveloperChecker;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.CommonResponse;

import lombok.RequiredArgsConstructor;

/** 표준 사전과 인터페이스 화면의 공통 환경 배지를 제공한다. */
@RestController
@RequiredArgsConstructor
public class DevEnvironmentController {
    private final DeveloperChecker checker;
    private final DevEnvironment environment;

    @GetMapping("/api/dev/env")
    public CommonResponse<DevEnvironment.Info> getEnvironment() {
        String loginId = checker.requireDeveloper();
        if (checker.availableMenus(loginId).stream().noneMatch(code -> code.startsWith("DVP_"))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        return CommonResponse.ok(environment.info());
    }
}
