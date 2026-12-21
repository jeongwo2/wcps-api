package com.ruda.wcp.module.system.position.controller;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.system.position.dto.response.PositionSummaryResponse;
import com.ruda.wcp.module.system.position.service.PositionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 직급직무 관리 화면의 관리자 API. */
@RestController
@RequestMapping("/api/admin/positions")
@RequiredArgsConstructor
public class PositionAdminController {
    private final PositionService positionService;

    @GetMapping("/summary")
    public CommonResponse<PositionSummaryResponse> summary() {
        return CommonResponse.ok(positionService.getTypeSummary());
    }
}
