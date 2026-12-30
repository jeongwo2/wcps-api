package com.ruda.wcp.module.devportal.doc.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.devportal.doc.dto.FunctionSpecs;
import com.ruda.wcp.module.devportal.doc.service.FunctionSpecService;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** 화면 프로그램 기준 기능 명세 및 추적표를 제공한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dev/docs")
public class FunctionSpecController {
    private final FunctionSpecService service;

    @GetMapping(params = "doc_type=FUNC")
    public CommonResponse<DevPage<FunctionSpecs.Row>> list(@Valid PageCondition page,
            @RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(name = "biz_mod", required = false) @Size(max = 10) String biz,
            @RequestParam(name = "include_inactive", defaultValue = "N") @YesNo String includeInactive) {
        return CommonResponse.ok(service.list(page, q, biz, "Y".equals(includeInactive)));
    }

    @GetMapping(value = "/{progId}", params = "doc_type=FUNC")
    public CommonResponse<FunctionSpecs.Detail> detail(@PathVariable @Positive Long progId) {
        return CommonResponse.ok(service.detail(progId));
    }

    @GetMapping("/{progId}/apis")
    public CommonResponse<FunctionSpecs.Items<FunctionSpecs.Api>> apis(@PathVariable @Positive Long progId) {
        return CommonResponse.ok(service.apis(progId));
    }

    @GetMapping("/{progId}/tables")
    public CommonResponse<FunctionSpecs.Items<FunctionSpecs.Table>> tables(@PathVariable @Positive Long progId) {
        return CommonResponse.ok(service.tables(progId));
    }

    @GetMapping("/{progId}/sources")
    public CommonResponse<FunctionSpecs.Sources> sources(@PathVariable @Positive Long progId) {
        return CommonResponse.ok(service.sources(progId));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) @Size(max = 100) String q,
            @RequestParam(name = "biz_mod", required = false) @Size(max = 10) String biz,
            @RequestParam(name = "include_inactive", defaultValue = "N") @YesNo String includeInactive,
            @RequestParam(name = "include_none", defaultValue = "Y") @YesNo String includeNone) {
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename("function-trace.xlsx").build().toString())
                .body(service.export(q, biz, "Y".equals(includeInactive), "Y".equals(includeNone)));
    }
}
