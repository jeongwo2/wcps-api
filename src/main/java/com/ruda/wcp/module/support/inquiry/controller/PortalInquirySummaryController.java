package com.ruda.wcp.module.support.inquiry.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.support.inquiry.service.InquiryService;

import lombok.RequiredArgsConstructor;

/** 문의 요약의 소유권·메뉴 권한은 기존 문의 서비스에서 검증한다. */
@RestController
@RequestMapping("/api/portal/inquiries")
@RequiredArgsConstructor
public class PortalInquirySummaryController {
    private final InquiryService service;

    @GetMapping("/summary")
    public CommonResponse<InquiryService.Summary> summary() {
        return CommonResponse.ok(service.getSummary());
    }
}
