package com.ruda.wcp.module.master.securitypolicy.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.master.securitypolicy.dto.request.SecurityPolicyUpdateRequest;
import com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyChange;
import com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyImpactCounts;
import com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyResponse;
import com.ruda.wcp.module.master.securitypolicy.service.SecurityPolicyService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/** 시스템에 저장된 로그인 보안 정책을 조회·비교·수정한다. */
@RestController
@RequestMapping("/api/com/systems/{sysId}/security-policy")
@RequiredArgsConstructor
public class SystemSecurityPolicyController {

    private final SecurityPolicyService securityPolicyService;

    @GetMapping
    public CommonResponse<SecurityPolicyResponse> get(@PathVariable @Positive Long sysId) {
        return CommonResponse.ok(securityPolicyService.getPolicy(sysId));
    }

    @GetMapping("/histories")
    public CommonResponse<PageResponse<CamelHashMap>> getHistories(@PathVariable @Positive Long sysId,
            @Valid @ModelAttribute PageCondition page) {
        return CommonResponse.ok(securityPolicyService.getHistories(sysId, page));
    }

    @PostMapping("/impact")
    public CommonResponse<List<SecurityPolicyChange>> preview(@PathVariable @Positive Long sysId,
            @Valid @RequestBody SecurityPolicyUpdateRequest request) {
        return CommonResponse.ok(securityPolicyService.preview(sysId, request));
    }

    @PostMapping("/impact-counts")
    public CommonResponse<SecurityPolicyImpactCounts> impactCounts(@PathVariable @Positive Long sysId,
            @Valid @RequestBody SecurityPolicyUpdateRequest request) {
        return CommonResponse.ok(securityPolicyService.impactCounts(sysId, request));
    }

    @PutMapping
    public CommonResponse<SecurityPolicyResponse> update(@PathVariable @Positive Long sysId,
            @Valid @RequestBody SecurityPolicyUpdateRequest request) {
        return CommonResponse.ok(securityPolicyService.updatePolicy(sysId, request));
    }
}
