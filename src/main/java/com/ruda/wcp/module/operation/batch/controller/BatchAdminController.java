package com.ruda.wcp.module.operation.batch.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminRequests;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminResponses;
import com.ruda.wcp.module.operation.batch.service.BatchAdminService;
import com.ruda.wcp.module.operation.batch.service.BatchLaunchService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.controller.BatchAdminController
 * 프로그램 목적: 배치스케줄 관리(OAM_BATCH_MGT) REST API (/api/oam/batches). 요청 검증 후 Service 에 위임한다(업무 로직 없음).
 *  - 기존 /api/operation/batch-jobs(BatchJobController)는 그대로 두고 이 화면 전용 경로를 추가했다.
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "운영감사 - 배치스케줄 관리(OAM_BATCH_MGT)")
@RestController // JSON 응답 Controller
@RequestMapping("/api/oam/batches")
@Validated // @PathVariable·@RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class BatchAdminController {

    private final BatchAdminService service;
    private final BatchLaunchService launchService;

    @Operation(summary = "작업 목록(직전결과·다음 실행·칩 건수)")
    @GetMapping("/jobs")
    public CommonResponse<BatchAdminResponses.JobList> getJobs(@Valid @ModelAttribute BatchAdminRequests.JobSearch condition) {
        return CommonResponse.ok(service.getJobs(condition));
    }

    @Operation(summary = "작업 단건(허용 파라미터·version)")
    @GetMapping("/jobs/{batchJobId}")
    public CommonResponse<BatchAdminResponses.JobDetail> getJob(@PathVariable @Positive Long batchJobId) {
        return CommonResponse.ok(service.getJob(batchJobId));
    }

    @Operation(summary = "작업 등록(서버에 실행 프로그램이 있는 작업만)")
    @PostMapping("/jobs")
    public ResponseEntity<CommonResponse<BatchAdminResponses.SaveResult>> createJob(@Valid @RequestBody BatchAdminRequests.JobSave request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(CommonResponse.ok(service.saveJob(null, request)));
    }

    @Operation(summary = "작업 수정(스케줄·설정, version 필수)")
    @PutMapping("/jobs/{batchJobId}")
    public CommonResponse<BatchAdminResponses.SaveResult> updateJob(@PathVariable @Positive Long batchJobId,
            @Valid @RequestBody BatchAdminRequests.JobSave request) {
        return CommonResponse.ok(service.saveJob(batchJobId, request));
    }

    @Operation(summary = "cron 미리보기(한글 해석·다음 3회)")
    @GetMapping("/cron-preview")
    public CommonResponse<BatchAdminResponses.CronPreview> previewCron(@RequestParam(name = "cron_expr") @NotBlank @Size(max = 50) String cronExpr) {
        return CommonResponse.ok(service.previewCron(cronExpr));
    }

    @Operation(summary = "등록 가능한 작업(서버에 실행 프로그램이 있는 것)")
    @GetMapping("/registry")
    public CommonResponse<List<BatchAdminResponses.RegistryRow>> getRegistry() {
        return CommonResponse.ok(service.getRegistry());
    }

    @Operation(summary = "작업의 실행 이력")
    @GetMapping("/jobs/{batchJobId}/executions")
    public CommonResponse<BatchAdminResponses.RunList> getRuns(@PathVariable @Positive Long batchJobId,
            @Valid @ModelAttribute BatchAdminRequests.RunSearch condition) {
        return CommonResponse.ok(service.getRuns(batchJobId, condition));
    }

    @Operation(summary = "실행 상세(Step 기록은 없어 steps 는 빈 목록)")
    @GetMapping("/executions/{batchRunId}/steps")
    public CommonResponse<BatchAdminResponses.RunDetail> getRunDetail(@PathVariable @Positive Long batchRunId) {
        return CommonResponse.ok(service.getRunDetail(batchRunId));
    }

    @Operation(summary = "수동 실행(202, 비동기)")
    @PostMapping("/jobs/{batchJobId}/run")
    public ResponseEntity<CommonResponse<BatchAdminResponses.RunAccepted>> run(@PathVariable @Positive Long batchJobId,
            @Valid @RequestBody BatchAdminRequests.RunRequest request) {
        return ResponseEntity.accepted().body(CommonResponse.ok(launchService.run(batchJobId, request)));
    }

    @Operation(summary = "실패 실행 재실행(처음부터, 202)")
    @PostMapping("/executions/{batchRunId}/restart")
    public ResponseEntity<CommonResponse<BatchAdminResponses.RunAccepted>> restart(@PathVariable @Positive Long batchRunId,
            @Valid @RequestBody BatchAdminRequests.ReasonRequest request) {
        return ResponseEntity.accepted().body(CommonResponse.ok(launchService.restart(batchRunId, request.reason())));
    }
}

/* ============================================================================
 * [코드 리뷰] 배치스케줄 관리 컨트롤러. 요청 검증(@Valid·@Positive)과 응답 변환만 한다. 인가(최고관리자)는 Service 가 서버에서 판단한다.
 * - 개선점: TODO:[개선안] 중지(stop) API 는 중단 가능한 실행기(Spring Batch JobOperator) 도입 후 추가한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 202 Accepted: 요청은 받았지만 처리는 아직 끝나지 않았다는 뜻이라, 비동기 실행 API 에 쓴다.
 * 2) @Validated: 경로·쿼리 변수 제약(@Positive 등)은 클래스에 이 어노테이션이 있어야 검사된다.
 * ============================================================================
 */
