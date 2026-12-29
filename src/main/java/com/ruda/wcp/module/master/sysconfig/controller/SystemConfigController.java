package com.ruda.wcp.module.master.sysconfig.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSaveRequest;
import com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSearchRequest;
import com.ruda.wcp.module.master.sysconfig.dto.response.SysConfigResponse;
import com.ruda.wcp.module.master.sysconfig.service.SysConfigService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** 시스템 관리의 환경설정 탭. 시스템 식별자는 URL에서 가져온다. */
@RestController
@RequestMapping("/api/com/systems/{sysId}/configs")
@RequiredArgsConstructor
public class SystemConfigController {

    private final SysConfigService sysConfigService;

    @GetMapping
    public CommonResponse<PageResponse<SysConfigResponse>> list(@PathVariable @Positive Long sysId,
            @Valid @ModelAttribute SysConfigSearchRequest condition) {
        return CommonResponse.ok(sysConfigService.getConfigs(sysId, condition));
    }

    @GetMapping("/{configId}")
    public CommonResponse<SysConfigResponse> get(@PathVariable @Positive Long sysId, @PathVariable @Positive Long configId) {
        return CommonResponse.ok(sysConfigService.getConfig(sysId, configId));
    }

    @GetMapping("/check-key")
    public CommonResponse<AvailabilityResponse> checkKey(@PathVariable @Positive Long sysId,
            @RequestParam("conf_key") @NotBlank @Size(max = 50) String key) {
        return CommonResponse.ok(sysConfigService.checkKey(sysId, key));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<SysConfigResponse> create(@PathVariable @Positive Long sysId,
            @Valid @RequestBody SysConfigSaveRequest request) {
        return CommonResponse.ok(sysConfigService.createConfig(sysId, request));
    }

    @PutMapping("/{configId}")
    public CommonResponse<SysConfigResponse> update(@PathVariable @Positive Long sysId, @PathVariable @Positive Long configId,
            @Valid @RequestBody SysConfigSaveRequest request) {
        return CommonResponse.ok(sysConfigService.updateConfig(sysId, configId, request));
    }
}
