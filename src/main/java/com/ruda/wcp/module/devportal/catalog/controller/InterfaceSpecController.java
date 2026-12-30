package com.ruda.wcp.module.devportal.catalog.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.devportal.catalog.dto.InterfaceSpecDtos.Detail;
import com.ruda.wcp.module.devportal.catalog.dto.InterfaceSpecDtos.Row;
import com.ruda.wcp.module.devportal.catalog.dto.InterfaceSpecDtos.Run;
import com.ruda.wcp.module.devportal.catalog.service.InterfaceSpecService;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSearchRequest;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/** 기존 연계 문서와 실행 이력을 인터페이스 명세 화면에 제공한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dev/catalog/interfaces")
public class InterfaceSpecController {
    private final InterfaceSpecService service;

    @GetMapping
    public CommonResponse<DevPage<Row>> list(@Valid DevDocSearchRequest query,
            @RequestParam(name = "env_code", required = false) @Pattern(regexp = "DEV|STG") String env) {
        return CommonResponse.ok(service.list(query, env));
    }

    @GetMapping("/{id}")
    public CommonResponse<Detail> detail(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.detail(id));
    }

    @GetMapping("/{id}/runs")
    public CommonResponse<List<Run>> runs(@PathVariable @Positive Long id,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        return CommonResponse.ok(service.runs(id, size));
    }

}
