package com.ruda.wcp.module.devportal.standard.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardReviewQuery;
import com.ruda.wcp.module.devportal.standard.dto.response.StandardReviewViews;
import com.ruda.wcp.module.devportal.standard.service.StandardService;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: StandardReviewQueryController.java
 * 프로그램 목적: 데이터 사전 검토 탭의 목록·상세·요약 조회를 제공한다.
 * 코딩 순서: 파라미터 검증 → 검토 범위 판단을 서비스에 위임 → 공통 응답 반환
 * 변경이력: 2026.12.28 검토 탭 조회 경로 추가
 * ============================================================================
 */
@RestController // 검토 조회 요청을 JSON 응답으로 변환한다.
@RequiredArgsConstructor
@RequestMapping("/api/dev/standards/reviews")
public class StandardReviewQueryController {
    private final StandardService service;

    /** 페이징 요청에는 검토 탭 계약의 list/total을 반환한다. */
    @GetMapping(params = "page")
    public CommonResponse<DevPage<StandardReviewViews.Row>> page(@Valid StandardReviewQuery query) {
        return CommonResponse.ok(service.getReviewPage(query));
    }

    @GetMapping(params = {"st", "!page"})
    public CommonResponse<DevPage<StandardReviewViews.Row>> pageByState(@Valid StandardReviewQuery query) {
        return page(query);
    }

    @GetMapping("/summary")
    public CommonResponse<StandardReviewViews.Summary> summary() {
        return CommonResponse.ok(service.getReviewSummary());
    }

    @GetMapping("/{id}")
    public CommonResponse<StandardReviewViews.Detail> detail(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.getReviewDetail(id));
    }
}

/*
 * [코드 리뷰] 기존 status 조회와 화면의 페이지 조회를 같은 URL의 요청 조건으로 구분한다.
 * [핵심 개념] 1) params 매핑으로 기존 호출 형식을 보존한다. 2) @Positive는 잘못된 식별자를 서비스 호출 전에 거부한다.
 */
