package com.ruda.wcp.module.platform.approval.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpStatus;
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

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalDecisionRequest;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalSubmitRequest;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalFormResponse;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalResponse;
import com.ruda.wcp.module.platform.approval.dto.response.WaitingApprovalResponse;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalSubmitResponse;
import com.ruda.wcp.module.platform.approval.dto.response.ApproverResponse;
import com.ruda.wcp.module.platform.approval.service.ApprovalService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.platform.approval.controller.ApprovalController
 * 프로그램 목적: 순차 전자결재 REST API(/api/platform/approvals)의 요청을 받아 ApprovalService 로 전달한다.
 *  - 책임      : 요청 검증(@Valid·@Positive)과 응답 변환만 한다. 결재 규칙·권한(현재 결재자)은 Service 에서 판단한다.
 *  - 사용처    : 결재 상신·결재 대기함·결재 완료함 화면
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Slf4j
@RestController
@RequestMapping("/api/platform/approvals")
@RequiredArgsConstructor
public class ApprovalController {
    private final ApprovalService approvalService;
    @GetMapping("/default-line")
    public CommonResponse<List<Long>> defaultLine() {
        log.info("[Controller] ApprovalController.defaultLine request"); return CommonResponse.ok(approvalService.getDefaultLine()); }

    /** 결재선에 지정할 수 있는 사용자 목록. */
    @GetMapping("/approvers")
    public CommonResponse<List<ApproverResponse>> getApprovers() {
        log.info("[Controller] ApprovalController.getApprovers request");
        return CommonResponse.ok(approvalService.getApprovers());
    }

    /** 결재 상신 또는 임시저장. 성공하면 201. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<ApprovalSubmitResponse> submit(@Valid @RequestBody ApprovalSubmitRequest request) {
        log.info("[Controller] ApprovalController.submit request");
        return CommonResponse.ok(approvalService.submit(request));
    }

    /** 결재 양식 목록(양식 선택·전결 기준). */
    @GetMapping("/forms")
    public CommonResponse<List<ApprovalFormResponse>> getForms() {
        log.info("[Controller] ApprovalController.getForms request");
        return CommonResponse.ok(approvalService.getForms());
    }

    /** 문서 상세(임시저장 불러오기 포함). 기안자·결재선 구성원만 조회한다. */
    @GetMapping("/{aprvDocId}")
    public CommonResponse<ApprovalResponse> getDetail(@PathVariable @Positive Long aprvDocId) {
        log.info("[Controller] ApprovalController.getDetail request");
        return CommonResponse.ok(approvalService.getDetail(aprvDocId));
    }

    /** 임시저장 문서 수정(자동 저장)·상신 전환. version 으로 동시 수정과 중복 상신을 막는다. */
    @PutMapping("/{aprvDocId}")
    public CommonResponse<ApprovalSubmitResponse> updateDraft(@PathVariable @Positive Long aprvDocId,
            @RequestParam @PositiveOrZero Long version, @Valid @RequestBody ApprovalSubmitRequest request) {
        log.info("[Controller] ApprovalController.updateDraft request");
        return CommonResponse.ok(approvalService.updateDraft(aprvDocId, version, request));
    }

    /** 결재 대기함: 내 순서가 된 문서. */
    @GetMapping("/waiting")
    public CommonResponse<List<WaitingApprovalResponse>> getWaiting() {
        log.info("[Controller] ApprovalController.getWaiting request");
        return CommonResponse.ok(approvalService.getWaiting());
    }

    /** 내가 기안한 문서 (상태·키워드 조건은 선택). */
    @GetMapping("/mine")
    public CommonResponse<List<ApprovalResponse>> getMine(
            @RequestParam(required = false) @Size(max = 20) String status,
            @RequestParam(required = false) @Size(max = 100) String keyword) {
        log.info("[Controller] ApprovalController.getMine request");
        return CommonResponse.ok(approvalService.getMine(status, keyword));
    }

    /** 승인·반려. 요청의 version 으로 동시 처리를 막는다. */
    @PatchMapping("/{aprvDocId}/decision")
    public CommonResponse<ApprovalSubmitResponse> decide(@PathVariable @Positive Long aprvDocId,
            @Valid @RequestBody ApprovalDecisionRequest request) {
        log.info("[Controller] ApprovalController.decide request");
        return CommonResponse.ok(approvalService.decide(aprvDocId, request));
    }

    /** 기안자가 결재 시작 전 문서를 회수. */
    @PatchMapping("/{aprvDocId}/withdraw")
    public CommonResponse<Void> withdraw(@PathVariable @Positive Long aprvDocId,
            @RequestParam @PositiveOrZero Long version) {
        log.info("[Controller] ApprovalController.withdraw request");
        approvalService.withdraw(aprvDocId, version);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 전자결재 컨트롤러(/api/platform/approvals). 상신·대기함·승인/반려·회수를 ApprovalService 에 전달한다.
 * - 사용처: 전자결재 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
