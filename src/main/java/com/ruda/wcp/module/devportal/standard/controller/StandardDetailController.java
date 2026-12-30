package com.ruda.wcp.module.devportal.standard.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardRequestSearch;
import com.ruda.wcp.module.devportal.standard.dto.response.StandardResponses;
import com.ruda.wcp.module.devportal.support.dto.DevPage;
import com.ruda.wcp.module.devportal.standard.service.StandardService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** 기존 표준 카탈로그와 본인 신청 데이터의 상세 조회를 제공한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dev/standards")
public class StandardDetailController {
    private final StandardService service;

    @GetMapping("/suggest")
    public CommonResponse<StandardResponses.Suggestion> suggest(
            @RequestParam(name = "kor_nm") @Size(min = 1, max = 100) String koreanName,
            @RequestParam @Pattern(regexp = "TERM|WORD|DOMAIN") String type) {
        return CommonResponse.ok(service.suggest(koreanName, type));
    }

    @GetMapping("/terms/{id}")
    public CommonResponse<TermDetail> term(@PathVariable @Positive Long id) {
        return CommonResponse.ok(new TermDetail(service.getTerm(id), service.getTermWords(id)));
    }

    @GetMapping("/domains/{id}")
    public CommonResponse<DomainDetail> domain(@PathVariable @Positive Long id) {
        return CommonResponse.ok(new DomainDetail(service.getDomain(id)));
    }

    @GetMapping("/codes/{group}")
    public CommonResponse<CodeDetail> codes(@PathVariable @Pattern(regexp = "[A-Za-z0-9_-]{1,50}") String group) {
        return CommonResponse.ok(new CodeDetail(service.getCodeGroup(group)));
    }

    @GetMapping(value = "/requests", params = "page")
    public CommonResponse<DevPage<StandardResponses.Request>> requests(@Valid StandardRequestSearch query) {
        return CommonResponse.ok(service.getOwnedRequests(query));
    }

    @GetMapping(value = "/requests", params = {"mine", "!page"})
    public CommonResponse<DevPage<StandardResponses.Request>> myRequests(@Valid StandardRequestSearch query) {
        return requests(query);
    }

    @GetMapping("/requests/summary")
    public CommonResponse<StandardResponses.RequestSummary> requestSummary() {
        return CommonResponse.ok(service.getOwnedRequestSummary());
    }

    @GetMapping("/requests/{id}")
    public CommonResponse<RequestDetail> request(@PathVariable @Positive Long id) {
        return CommonResponse.ok(new RequestDetail(service.getMyRequest(id)));
    }

    public record TermDetail(StandardResponses.Term term, List<StandardResponses.Word> words) {
    }

    public record DomainDetail(StandardResponses.Domain domain) {
    }

    public record CodeDetail(List<StandardResponses.Code> codes) {
    }

    public record RequestDetail(StandardResponses.Request request) {
    }
}
