package com.ruda.wcp.module.adminportal.dashboard.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.adminportal.dashboard.dto.StatisticsReport;
import com.ruda.wcp.module.adminportal.dashboard.service.StatisticsReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** 기존 /admin/statistics?days 계약은 유지하고 보고서 전용 조건을 분리한다. */
@Slf4j
@RestController @RequestMapping("/api/admin/statistics/report") @RequiredArgsConstructor
public class StatisticsReportController {
    private final StatisticsReportService service;
    @GetMapping
    public CommonResponse<StatisticsReport> report(@Valid @ModelAttribute StatisticsReport.Search search) {
        log.info("[Controller] StatisticsReportController.report request");
        return CommonResponse.ok(service.report(search));
    }
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@Valid @ModelAttribute StatisticsReport.Search search) {
        log.info("[Controller] StatisticsReportController.export request");
        var file = service.export(search);
        return ResponseEntity.ok().header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header("Content-Disposition", SecureFileUtils.attachmentHeader(file.fileName()))
                .header("Cache-Control", "no-store").header("X-Content-Type-Options", "nosniff").body(file.content());
    }
}
