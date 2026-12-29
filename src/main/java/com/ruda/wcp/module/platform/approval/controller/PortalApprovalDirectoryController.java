package com.ruda.wcp.module.platform.approval.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.platform.approval.service.PortalApprovalDirectoryService;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

/** 결재선 지정용 사용자 검색. */
@RestController
@RequestMapping("/api/portal/directory")
@RequiredArgsConstructor
public class PortalApprovalDirectoryController {
    private final PortalApprovalDirectoryService service;

    @GetMapping
    public ResponseEntity<CommonResponse<PageResponse<PortalApprovalDirectoryService.Candidate>>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(name = "dept_id", required = false) Long deptId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(service.search(keyword, deptId, page, size,
                        WebRequestUtils.getClientIp(request))));
    }
}
