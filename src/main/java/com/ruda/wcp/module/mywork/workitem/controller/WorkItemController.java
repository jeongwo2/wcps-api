package com.ruda.wcp.module.mywork.workitem.controller;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemApproveRequest;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemBatchRequest;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemRejectRequest;
import com.ruda.wcp.module.mywork.workitem.dto.request.WorkItemSearchRequest;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.ActionResult;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.BatchResult;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.Detail;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.ListItem;
import com.ruda.wcp.module.mywork.workitem.dto.response.WorkItemResponses.Summary;
import com.ruda.wcp.module.mywork.workitem.service.WorkItemService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/**
 * 내 결재·처리함(PM_DSH_0102) REST API. 로그인 사용자 본인의 결재선·기안 문서만 다룬다(IDOR 는 결재 엔진이 서버에서 검증).
 * 업무 로직·try-catch 없음, 오류는 GlobalExceptionHandler 가 변환한다.
 */
@Tag(name = "내 업무 - 내 결재·처리함")
@RestController // JSON 응답 Controller
@RequestMapping("/api/workflow/work-items")
@Validated // @PathVariable 제약 검증
@RequiredArgsConstructor // final 필드 생성자 주입
public class WorkItemController {

    private final WorkItemService workItemService;

    @Operation(summary = "탭별 미처리 건수")
    @GetMapping("/summary")
    public CommonResponse<Summary> getSummary(@Valid @ModelAttribute WorkItemSearchRequest condition) {
        return CommonResponse.ok(workItemService.getWorkItemSummary(condition));
    }

    @Operation(summary = "목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<ListItem>> getWorkItems(@Valid @ModelAttribute WorkItemSearchRequest condition) {
        return CommonResponse.ok(workItemService.getWorkItems(condition));
    }

    @Operation(summary = "상세 조회(결재선·의견 포함)")
    @GetMapping("/{workItemId}")
    public CommonResponse<Detail> getDetail(@PathVariable @Positive Long workItemId) {
        return CommonResponse.ok(workItemService.getWorkItemDetail(workItemId));
    }

    @Operation(summary = "단건 승인")
    @PostMapping("/{workItemId}/approve")
    public CommonResponse<ActionResult> approve(@PathVariable @Positive Long workItemId,
            @Valid @RequestBody(required = false) WorkItemApproveRequest request) {
        return CommonResponse.ok(workItemService.approveWorkItem(workItemId,
                request != null ? request : new WorkItemApproveRequest(null, null)));
    }

    @Operation(summary = "단건 반려(사유 필수)")
    @PostMapping("/{workItemId}/reject")
    public CommonResponse<ActionResult> reject(@PathVariable @Positive Long workItemId,
            @Valid @RequestBody WorkItemRejectRequest request) {
        return CommonResponse.ok(workItemService.rejectWorkItem(workItemId, request));
    }

    @Operation(summary = "선택 일괄승인(1~50건)")
    @PostMapping("/batch-approve")
    public CommonResponse<BatchResult> batchApprove(@Valid @RequestBody WorkItemBatchRequest request) {
        return CommonResponse.ok(workItemService.batchApproveWorkItems(request));
    }
}
