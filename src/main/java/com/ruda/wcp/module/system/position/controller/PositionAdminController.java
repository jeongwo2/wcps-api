package com.ruda.wcp.module.system.position.controller;

import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.system.position.PositionPatterns;
import com.ruda.wcp.module.system.position.dto.request.PositionSearchRequest.AdminPositionType;
import jakarta.validation.constraints.Pattern;
import com.ruda.wcp.module.system.position.dto.response.PositionSummaryResponse;
import com.ruda.wcp.module.system.position.service.PositionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 직급직무 관리 화면의 관리자 API. */
@RestController
@RequestMapping("/api/admin/positions")
@RequiredArgsConstructor
public class PositionAdminController {
    private final PositionService positionService;

    @GetMapping("/code-check")
    public CommonResponse<AvailabilityResponse> checkCode(
            @RequestParam("position_type") AdminPositionType type,
            @RequestParam("position_code") @Pattern(regexp = PositionPatterns.CODE) String code) {
        return CommonResponse.ok(positionService.checkCode(type.toStandardType(), code, null));
    }

    @GetMapping("/summary")
    public CommonResponse<PositionSummaryResponse> summary() {
        return CommonResponse.ok(positionService.getTypeSummary());
    }
}
