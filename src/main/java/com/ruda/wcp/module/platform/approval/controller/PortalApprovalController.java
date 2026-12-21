package com.ruda.wcp.module.platform.approval.controller;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.platform.approval.dto.request.PortalDraftRequest;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalResponse;
import com.ruda.wcp.module.platform.approval.dto.response.PortalDraftResponses;
import com.ruda.wcp.module.platform.approval.service.DraftSubmissionService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** 포털 기안 작성 화면 API. 상태·권한은 서비스에서 검증한다. */
@Validated
@RestController
@RequestMapping("/api/portal/approvals")
@RequiredArgsConstructor
public class PortalApprovalController {
    private final DraftSubmissionService service;

    @GetMapping
    public CommonResponse<PortalDraftResponses.Page> list(
            @RequestParam(defaultValue = "DRAFT") String box,
            @RequestParam(defaultValue = "MINE") String scope,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) @Size(max = 100) String keyword,
            @RequestParam(required = false) String urgent,
            @RequestParam(defaultValue = "submitted_at,desc") String sort,
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return CommonResponse.ok(service.list(box, scope, from, to, keyword, urgent, sort, page, size));
    }

    @GetMapping("/summary")
    public CommonResponse<PortalDraftResponses.Summary> summary() {
        return CommonResponse.ok(service.summary());
    }

    @GetMapping("/{id}")
    public CommonResponse<ApprovalResponse> detail(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.detail(id));
    }

    @GetMapping("/forms")
    public CommonResponse<PortalDraftResponses.Forms> forms(
            @RequestParam(required = false) @Size(max = 100) String keyword,
            @RequestParam(defaultValue = "N") String all) {
        if (!"Y".equals(all) && !"N".equals(all)) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        return CommonResponse.ok(service.forms(keyword, "Y".equals(all)));
    }

    @GetMapping("/forms/{formId}")
    public CommonResponse<PortalDraftResponses.Form> form(@PathVariable @Positive Long formId) {
        return CommonResponse.ok(service.formDetail(formId));
    }

    @PutMapping("/forms/{formId}/favorite")
    public CommonResponse<FavoriteResult> favorite(@PathVariable @Positive Long formId,
            @Valid @RequestBody FavoriteRequest request) {
        return CommonResponse.ok(new FavoriteResult(service.favorite(formId, "Y".equals(request.favYn()))));
    }

    @GetMapping("/line-suggest")
    public CommonResponse<PortalDraftResponses.LineSuggestion> suggest(
            @RequestParam(name = "form_id", required = false) @Positive Long formId,
            @RequestParam(name = "draft_dept_id", required = false) @Positive Long draftDeptId) {
        return CommonResponse.ok(service.suggest(formId, draftDeptId));
    }

    @PostMapping("/drafts")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<PortalDraftResponses.Save> createDraft(@Valid @RequestBody PortalDraftRequest request) {
        if (request.docId() != null) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        return CommonResponse.ok(service.save(request, true, null));
    }

    @PutMapping("/drafts/{id}")
    public CommonResponse<PortalDraftResponses.Save> updateDraft(@PathVariable @Positive Long id,
            @Valid @RequestBody PortalDraftRequest request) {
        return CommonResponse.ok(service.save(request, true, id));
    }

    @DeleteMapping("/drafts/{id}")
    public CommonResponse<PortalDraftResponses.Deleted> deleteDraft(@PathVariable @Positive Long id,
            @RequestParam @PositiveOrZero Long version) {
        return CommonResponse.ok(service.delete(id, version));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<PortalDraftResponses.Save> submit(@Valid @RequestBody PortalDraftRequest request) {
        return CommonResponse.ok(service.save(request, false, null));
    }

    @PostMapping("/{id}/actions")
    public CommonResponse<PortalDraftResponses.Action> action(@PathVariable @Positive Long id,
            @Valid @RequestBody ActionRequest request) {
        if (!"WITHDRAW".equals(request.action())) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        return CommonResponse.ok(service.withdraw(id, request.version()));
    }

    @PostMapping("/{id}/copy")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<PortalDraftResponses.Copy> copy(@PathVariable @Positive Long id,
            @Valid @RequestBody CopyRequest request) {
        return CommonResponse.ok(service.copy(id, request.includeLines(), request.includeUrgent(),
                request.includeFiles()));
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record FavoriteRequest(@jakarta.validation.constraints.NotNull
            @jakarta.validation.constraints.Pattern(regexp = "Y|N") String favYn) { }
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record FavoriteResult(boolean favYn) { }
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ActionRequest(String action, @jakarta.validation.constraints.NotNull
            @PositiveOrZero Long version, String comment) { }
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CopyRequest(boolean includeFiles, boolean includeLines, boolean includeUrgent) { }
}
