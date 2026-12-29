package com.ruda.wcp.module.operation.log.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.operation.log.dto.request.AdminLogSearch;
import com.ruda.wcp.module.operation.log.dto.response.OpsStatusResponse;
import com.ruda.wcp.module.operation.log.service.AdminLogService;
import com.ruda.wcp.module.operation.log.service.AdminLogService.Kind;
import com.ruda.wcp.module.operation.log.service.OpsStatusService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

@RestController
@Validated
@RequiredArgsConstructor
public class AdminLogController {

    private static final String LOGS = "/api/oam/logs";
    private static final String KIND = "/{kind:login|pii|audit|deny|error}";
    private static final String REFERENCE = "/api/cim/histories";
    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final AdminLogService service;
    private final OpsStatusService opsStatusService;

    @GetMapping({LOGS + KIND, REFERENCE})
    public CommonResponse<PageResponse<CamelHashMap>> list(@PathVariable(required = false) String kind,
            @Valid @ModelAttribute AdminLogSearch search) {
        return CommonResponse.ok(service.search(resolve(kind), search));
    }

    @GetMapping({LOGS + KIND + "/summary", REFERENCE + "/summary"})
    public CommonResponse<List<CamelHashMap>> summary(@PathVariable(required = false) String kind,
            @Valid @ModelAttribute AdminLogSearch search) {
        return CommonResponse.ok(service.summary(resolve(kind), search));
    }

    @GetMapping(LOGS + "/login/fail-accounts")
    public CommonResponse<List<AdminLogService.LoginFailure>> failedAccounts(@Valid @ModelAttribute AdminLogSearch search) {
        return CommonResponse.ok(service.loginFailures(search, false));
    }

    @GetMapping(LOGS + "/login/fail-ips")
    public CommonResponse<List<AdminLogService.LoginFailure>> failedIps(@Valid @ModelAttribute AdminLogSearch search) {
        return CommonResponse.ok(service.loginFailures(search, true));
    }

    @GetMapping({LOGS + "/audit/meta", REFERENCE + "/targets"})
    public CommonResponse<List<String>> targets() {
        return CommonResponse.ok(service.targets());
    }

    @GetMapping({LOGS + KIND + "/{id:[0-9]+}", REFERENCE + "/{id:[0-9]+}"})
    public CommonResponse<CamelHashMap> detail(@PathVariable(required = false) String kind,
            @PathVariable @Positive long id) {
        return CommonResponse.ok(service.detail(resolve(kind), id));
    }

    @GetMapping(LOGS + "/error/{id:[0-9]+}")
    public CommonResponse<OpsStatusResponse.Detail> errorDetail(@PathVariable @Positive long id) {
        return CommonResponse.ok(opsStatusService.detail(id));
    }

    @PatchMapping(LOGS + "/error/{id}/status")
    public CommonResponse<OpsStatusResponse.Detail> updateStatus(@PathVariable @Positive long id,
            @Valid @RequestBody ErrorAction action) {
        return CommonResponse.ok(opsStatusService.save(id,
                new OpsStatusResponse.Action(action.status(), action.note(), action.version())));
    }

    @GetMapping(LOGS + "/error/{id}/actions")
    public CommonResponse<List<CamelHashMap>> actions(@PathVariable @Positive long id) {
        return CommonResponse.ok(service.actions(id));
    }

    @GetMapping(LOGS + "/trace/{traceId}")
    public CommonResponse<List<CamelHashMap>> trace(@PathVariable @Size(max = 64) String traceId) {
        return CommonResponse.ok(service.trace(traceId));
    }

    @PostMapping({LOGS + KIND + "/export", REFERENCE + "/export"})
    public ResponseEntity<byte[]> export(@PathVariable(required = false) String kind,
            @Valid @RequestBody ExportRequest request, HttpServletRequest http) {
        return exportFile(resolve(kind), request, http);
    }

    @PostMapping(LOGS + "/error/excel")
    public ResponseEntity<byte[]> exportErrors(@Valid @RequestBody ExportRequest request, HttpServletRequest http) {
        return exportFile(Kind.ERROR, request, http);
    }

    private ResponseEntity<byte[]> exportFile(Kind kind, ExportRequest request, HttpServletRequest http) {
        var file = service.export(kind, request.filters(), request.reason(), WebRequestUtils.getClientIp(http));
        return ResponseEntity.ok().contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    private static Kind resolve(String kind) {
        return kind == null ? Kind.REFERENCE : Kind.valueOf(kind.toUpperCase(java.util.Locale.ROOT));
    }

    public record ExportRequest(@Valid @NotNull AdminLogSearch filters,
            @NotBlank @Size(min = 10, max = 250) String reason) {}

    public record ErrorAction(@NotBlank @Pattern(regexp = "OPEN|IN_PROGRESS|CLOSED|IGNORED") String status,
            @NotNull @Size(max = 1000) String note, @NotNull @PositiveOrZero Long version) {}
}
