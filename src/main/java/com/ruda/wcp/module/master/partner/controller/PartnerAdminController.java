package com.ruda.wcp.module.master.partner.controller;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.global.logging.TraceIdFilter;
import com.ruda.wcp.module.master.partner.PartnerDuplicateException;
import com.ruda.wcp.module.master.partner.PartnerErrorCode;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests;
import com.ruda.wcp.module.master.partner.dto.PartnerResponses;
import com.ruda.wcp.module.master.partner.service.PartnerAdminService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: PartnerAdminController.java
 * 프로그램 목적: CIM_BP_MGT 거래처 관리의 요청을 검증하고 공통 응답으로 반환한다.
 * 변경이력: 2026.12.28 거래처 관리 API 8개 추가
 * ============================================================================
 */
@RestController // 거래처 JSON API와 XLSX 파일 응답
@RequestMapping("/api/cim/partners")
@RequiredArgsConstructor
public class PartnerAdminController {
    private final PartnerAdminService service;

    @GetMapping
    public CommonResponse<PageResponse<PartnerResponses.Row>> list(@Valid PartnerRequests.Search search) {
        return CommonResponse.ok(service.getList(search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CommonResponse<PartnerResponses.Detail>> detail(@PathVariable @Positive Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(CommonResponse.ok(service.getDetail(id)));
    }

    @GetMapping("/duplicate-check")
    public ResponseEntity<CommonResponse<PartnerResponses.Duplicate>> duplicate(
            @RequestParam(name = "biz_reg_no") @Size(max = 12) String number,
            @RequestParam(name = "bp_id", required = false) @Positive Long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(CommonResponse.ok(service.checkDuplicate(number, id)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<PartnerResponses.Saved> create(@Valid @RequestBody PartnerRequests.Save request) {
        return CommonResponse.ok(service.create(request));
    }

    @PutMapping("/{id}")
    public CommonResponse<PartnerResponses.Updated> update(@PathVariable @Positive Long id,
            @Valid @RequestBody PartnerRequests.Save request) {
        return CommonResponse.ok(service.update(id, request));
    }

    @PatchMapping("/{id}/use")
    public CommonResponse<PartnerResponses.Use> changeUse(@PathVariable @Positive Long id,
            @Valid @RequestBody PartnerRequests.Use request) {
        return CommonResponse.ok(service.changeUse(id, request));
    }

    @GetMapping("/{id}/histories")
    public CommonResponse<PageResponse<PartnerResponses.History>> histories(@PathVariable @Positive Long id, @Valid PageCondition page) {
        return CommonResponse.ok(service.getHistories(id, page));
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@Valid @RequestBody PartnerRequests.Export request, HttpServletRequest httpRequest) {
        ExportFile file = service.export(request, WebRequestUtils.getClientIp(httpRequest));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    /** 롤백 뒤 조회한 중복 후보의 ID·코드·이름만 반환한다. */
    @ExceptionHandler(PartnerDuplicateException.class)
    public ResponseEntity<CommonResponse<PartnerResponses.Duplicate>> duplicateResponse(PartnerDuplicateException ex) {
        var error = PartnerErrorCode.DUPLICATE;
        return ResponseEntity.status(error.getStatus()).cacheControl(CacheControl.noStore())
                .body(new CommonResponse<>(false, error.getCode(), error.getMessage(), service.duplicateAfterRollback(ex.number()),
                        null, TraceIdFilter.currentTraceId()));
    }
}

/*
 * [코드 리뷰] 권한, 버전, 상태 검사는 서비스에서 적용한다.
 * [핵심 개념] 1) 입력 제약은 Bean Validation에 선언한다. 2) 기존 공통 보안 체인이 변경 요청의 CSRF를 검사한다.
 */
