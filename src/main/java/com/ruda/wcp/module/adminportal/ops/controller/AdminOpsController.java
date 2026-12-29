package com.ruda.wcp.module.adminportal.ops.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.adminportal.ops.dto.OpsDtos;
import com.ruda.wcp.module.adminportal.ops.service.BatchRunService;
import com.ruda.wcp.module.adminportal.ops.service.FileAdminService;
import com.ruda.wcp.module.adminportal.ops.service.InquiryAdminService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.ops.controller.AdminOpsController
 * 프로그램 목적: Q&A 관리·첨부파일 관리·배치 운영 REST API(/api/admin/inquiries, /files, /batch-runs) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 최고관리자 인가와 상태 규칙은 Service 가 판단한다.
 *  - 사용처    : 관리자 FAQ·Q&A 관리, 첨부파일 관리, 배치 운영 화면
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - Q&A·첨부파일·배치 운영")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api")
@Validated // @PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class AdminOpsController {

    private final InquiryAdminService inquiryService;
    private final FileAdminService fileService;
    private final BatchRunService batchRunService;

    /**
     * 메소드명 : getInquiries
     * 하는 일  : GET /api/admin/inquiries 요청을 받아 inquiryService.getInquiries 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<OpsDtos.Inquiry>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/inquiries 호출
     * </pre>
     */
    @Operation(summary = "문의 목록(상태·검색어, 접수·처리 중 우선)")
    @GetMapping("/admin/inquiries")
    public CommonResponse<PageResponse<OpsDtos.Inquiry>> getInquiries(@Valid @ModelAttribute OpsDtos.InquirySearch condition) {
        log.info("[Controller] AdminOpsController.getInquiries request");
        return CommonResponse.ok(inquiryService.getInquiries(condition));
    }

    /**
     * 메소드명 : getInquiry
     * 하는 일  : GET /api/admin/inquiries/{inquiryId} 요청을 받아 inquiryService.getInquiry 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param inquiryId 경로 변수
     * @return 공통 응답(CommonResponse) - OpsDtos.Inquiry
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/inquiries/{inquiryId} 호출
     * </pre>
     */
    @Operation(summary = "문의 상세(본문·답변 포함)")
    @GetMapping("/admin/inquiries/{inquiryId}")
    public CommonResponse<OpsDtos.Inquiry> getInquiry(@PathVariable @Positive Long inquiryId) {
        log.info("[Controller] AdminOpsController.getInquiry request");
        return CommonResponse.ok(inquiryService.getInquiry(inquiryId));
    }

    /**
     * 메소드명 : startInquiry
     * 하는 일  : PATCH /api/admin/inquiries/{inquiryId}/start 요청을 받아 inquiryService.startProcessing 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param inquiryId 경로 변수
     * @return 공통 응답(CommonResponse) - OpsDtos.Inquiry
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/admin/inquiries/{inquiryId}/start 호출
     * </pre>
     */
    @Operation(summary = "문의 처리 시작(접수 → 처리 중)")
    @PatchMapping("/admin/inquiries/{inquiryId}/start")
    public CommonResponse<OpsDtos.Inquiry> startInquiry(@PathVariable @Positive Long inquiryId) {
        log.info("[Controller] AdminOpsController.startInquiry request");
        return CommonResponse.ok(inquiryService.startProcessing(inquiryId));
    }

    /**
     * 메소드명 : answerInquiry
     * 하는 일  : PATCH /api/admin/inquiries/{inquiryId}/answer 요청을 받아 inquiryService.answer 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param inquiryId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - OpsDtos.Inquiry
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/admin/inquiries/{inquiryId}/answer 호출
     * </pre>
     */
    @Operation(summary = "문의 답변 등록·수정(답변 완료 처리)")
    @PatchMapping("/admin/inquiries/{inquiryId}/answer")
    public CommonResponse<OpsDtos.Inquiry> answerInquiry(@PathVariable @Positive Long inquiryId, @Valid @RequestBody OpsDtos.Answer request) {
        log.info("[Controller] AdminOpsController.answerInquiry request");
        return CommonResponse.ok(inquiryService.answer(inquiryId, request));
    }

    /**
     * 메소드명 : getFiles
     * 하는 일  : GET /api/admin/files 요청을 받아 fileService.getFiles 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<OpsDtos.FileItem>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/files 호출
     * </pre>
     */
    @Operation(summary = "첨부파일 목록(삭제 여부·대상 유형·파일명)")
    @GetMapping({"/admin/files", "/com/files"})
    public CommonResponse<PageResponse<OpsDtos.FileItem>> getFiles(@Valid @ModelAttribute OpsDtos.FileSearch condition) {
        log.info("[Controller] AdminOpsController.getFiles request");
        return CommonResponse.ok(fileService.getFiles(condition));
    }

    /**
     * 메소드명 : getFileStats
     * 하는 일  : GET /api/admin/files/stats 요청을 받아 fileService.getStats 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - OpsDtos.FileStats
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/files/stats 호출
     * </pre>
     */
    @Operation(summary = "첨부파일 저장 현황(건수·용량·유형별·확장자별)")
    @GetMapping("/com/files/{fileId}")
    public CommonResponse<OpsDtos.FileItem> getFile(@PathVariable @Positive Long fileId) {
        return CommonResponse.ok(fileService.getFile(fileId));
    }

    @GetMapping({"/admin/files/stats", "/com/files/stats", "/com/files/summary"})
    public CommonResponse<OpsDtos.FileStats> getFileStats() {
        log.info("[Controller] AdminOpsController.getFileStats request");
        return CommonResponse.ok(fileService.getStats());
    }

    /**
     * 메소드명 : deleteFile
     * 하는 일  : DELETE /api/admin/files/{fileId} 요청을 받아 fileService.deleteFile 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param fileId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/admin/files/{fileId} 호출
     * </pre>
     */
    @Operation(summary = "첨부파일 삭제(논리 삭제)")
    @DeleteMapping({"/admin/files/{fileId}", "/com/files/{fileId}"})
    public CommonResponse<Void> deleteFile(@PathVariable @Positive Long fileId) {
        log.info("[Controller] AdminOpsController.deleteFile request");
        fileService.deleteFile(fileId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : getBatchRuns
     * 하는 일  : GET /api/admin/batch-runs 요청을 받아 batchRunService.getRuns 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<OpsDtos.Run>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/batch-runs 호출
     * </pre>
     */
    @Operation(summary = "배치 실행 이력(작업·상태)")
    @GetMapping("/admin/batch-runs")
    public CommonResponse<PageResponse<OpsDtos.Run>> getBatchRuns(@Valid @ModelAttribute OpsDtos.RunSearch condition) {
        log.info("[Controller] AdminOpsController.getBatchRuns request");
        return CommonResponse.ok(batchRunService.getRuns(condition));
    }

    /**
     * 메소드명 : retryBatchRun
     * 하는 일  : POST /api/admin/batch-runs/{runId}/retry 요청을 받아 batchRunService.requestRetry 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param runId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/admin/batch-runs/{runId}/retry 호출
     * </pre>
     */
    @Operation(summary = "실패한 배치 실행의 재처리 요청")
    @PostMapping("/admin/batch-runs/{runId}/retry")
    public CommonResponse<Void> retryBatchRun(@PathVariable @Positive Long runId) {
        log.info("[Controller] AdminOpsController.retryBatchRun request");
        batchRunService.requestRetry(runId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 관리자 운영 컨트롤러. 데이터 흐름: 요청 → 검증 → InquiryAdminService / FileAdminService / BatchRunService → CommonResponse.
 * - /files/stats 는 /files/{fileId} 보다 고정 경로라 먼저 매칭된다(GET 과 DELETE 는 메서드가 달라 충돌 없음).
 *
 * [초보자 핵심 개념 2가지]
 * 1) 하위 자원 동작: 문의 처리(start·answer), 재처리(retry)처럼 "자원 + 동작" 형태의 PATCH/POST 로 상태 변경을 표현한다.
 * 2) 목록은 검색 조건 객체: 쿼리 파라미터를 DTO 로 받으면 검증·페이징 규칙을 한 곳에서 공통 적용한다.
 * ============================================================================
 */
