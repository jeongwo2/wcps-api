package com.ruda.wcp.module.devportal.doc.controller;

import java.time.LocalDateTime;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.devportal.doc.dto.DevDocResponse;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSearchRequest;
import com.ruda.wcp.module.devportal.doc.service.DevDocService;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/** 활성 가이드의 목록과 검색 결과를 제공한다. */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/dev/docs")
public class GuideQueryController {
    private final DevDocService service;

    @GetMapping(params = {"type=GUIDE", "!keyword"})
    public CommonResponse<DevPage<GuideRow>> list(@Valid DevDocSearchRequest request) {
        return CommonResponse.ok(guides(request));
    }

    @GetMapping(value = "/search", params = "type=GUIDE")
    public CommonResponse<DevPage<GuideRow>> search(@RequestParam @Size(min = 2, max = 50) String q,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size) {
        var request = new DevDocSearchRequest();
        request.setType("GUIDE");
        request.setKeyword(q);
        request.setSize(size);
        return CommonResponse.ok(guides(request));
    }

    @GetMapping(value = "/{id}", params = {"for", "!doc_type"})
    public CommonResponse<GuideDetail> detail(@PathVariable @Positive Long id,
            @RequestParam(name = "for") @Pattern(regexp = "view|edit") String mode) {
        DevDocResponse document = service.getGuide(id, "edit".equals(mode));
        return CommonResponse.ok(new GuideDetail(document.id(), document.code(), document.title(), document.content(),
                document.updatedAt()));
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record GuideDetail(Long docId, String docCode, String title, String bodyMd, LocalDateTime updatedAt) {
    }

    private DevPage<GuideRow> guides(DevDocSearchRequest request) {
        var page = service.getDocs(request);
        return new DevPage<>(page.content().stream().map(GuideRow::from).toList(), page.totalCount());
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record GuideRow(Long docId, String docCode, String title, String summary, String statusCode,
            int sortNo, LocalDateTime updatedAt) {
        static GuideRow from(DevDocResponse document) {
            return new GuideRow(document.id(), document.code(), document.title(), document.summary(), "PUBLISHED",
                    document.sortOrder(), document.updatedAt());
        }
    }
}
