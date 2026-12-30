package com.ruda.wcp.module.devportal.catalog.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.devportal.catalog.dto.ApiSpecDtos;
import com.ruda.wcp.module.devportal.catalog.service.ApiSpecService;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** API 명세 목록·권한 연결 정보와 현재 서버의 Swagger 경로를 제공한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dev/catalog")
public class ApiSpecController {
    private static final String HTTP_METHOD = "GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS";

    private final ApiSpecService service;

    @GetMapping(value = "/apis", params = {"!keyword", "!method"})
    public CommonResponse<DevPage<ApiSpecDtos.Route>> apis(@Valid PageCondition page,
            @RequestParam(name = "module_code", required = false) @Size(max = 20) String module,
            @RequestParam(name = "http_method", required = false) @Pattern(regexp = HTTP_METHOD + "|^$") String method,
            @RequestParam(name = "map_state", required = false) ApiSpecDtos.MapState state,
            @RequestParam(name = "spec_status_code", required = false) @Size(max = 20) String specStatus,
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(required = false) @Pattern(regexp = "api_path,(asc|desc)") String sort) {
        return CommonResponse.ok(service.getApis(page, module, method, state, q, specStatus, sort));
    }

    @GetMapping("/apis/modules")
    public CommonResponse<ApiSpecDtos.Modules> modules() {
        return CommonResponse.ok(service.modules());
    }

    @GetMapping("/apis/{apiId}")
    public CommonResponse<ApiSpecDtos.Detail> api(@PathVariable @Positive Long apiId) {
        return CommonResponse.ok(service.getApi(apiId));
    }

    @GetMapping("/apis/unmapped")
    public CommonResponse<ApiSpecDtos.Detail> unmapped(
            @RequestParam(name = "http_method") @Pattern(regexp = HTTP_METHOD) String method,
            @RequestParam @Size(min = 1, max = 255) String path) {
        return CommonResponse.ok(service.getUnmapped(method, path));
    }

    @GetMapping("/error-codes")
    public CommonResponse<DevPage<ApiSpecDtos.Error>> errors(@Valid PageCondition page,
            @RequestParam(required = false) @Size(max = 50) String prefix,
            @RequestParam(required = false) @Size(max = 100) String q) {
        return CommonResponse.ok(service.errors(page, prefix, q));
    }

    @GetMapping("/swagger")
    public CommonResponse<ApiSpecDtos.Swagger> swagger() {
        return CommonResponse.ok(service.swagger());
    }
}
