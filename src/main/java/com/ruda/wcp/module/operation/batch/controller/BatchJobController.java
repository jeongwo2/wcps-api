package com.ruda.wcp.module.operation.batch.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.operation.batch.dto.request.BatchJobSaveRequest;
import com.ruda.wcp.module.operation.batch.dto.request.BatchJobSearchRequest;
import com.ruda.wcp.module.operation.batch.dto.response.BatchJobResponse;
import com.ruda.wcp.module.operation.batch.service.BatchJobService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.controller.BatchJobController
 * 프로그램 목적: 배치 작업 REST API (/api/operation/batch-jobs)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "배치·스케줄 관리")
@Slf4j
@RestController
@RequestMapping("/api/operation/batch-jobs")
@RequiredArgsConstructor
public class BatchJobController {

    private final BatchJobService batchJobService;

    /**
     * 메소드명 : getJobs
     * 하는 일  : GET /api/operation/batch-jobs 요청을 받아 batchJobService.getJobs 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<BatchJobResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/operation/batch-jobs 호출
     * </pre>
     */
    @Operation(summary = "배치 작업 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<BatchJobResponse>> getJobs(@Valid @ModelAttribute BatchJobSearchRequest condition) {
        log.info("[Controller] BatchJobController.getJobs request");
        return CommonResponse.ok(batchJobService.getJobs(condition));
    }

    /**
     * 메소드명 : createJob
     * 하는 일  : POST /api/operation/batch-jobs 요청을 받아 batchJobService.createJob 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - BatchJobResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/operation/batch-jobs 호출
     * </pre>
     */
    @Operation(summary = "배치 작업 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<BatchJobResponse> createJob(@Valid @RequestBody BatchJobSaveRequest request) {
        log.info("[Controller] BatchJobController.createJob request");
        return CommonResponse.ok(batchJobService.createJob(request));
    }

    /**
     * 메소드명 : updateJob
     * 하는 일  : PUT /api/operation/batch-jobs/{jobId} 요청을 받아 batchJobService.updateJob 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param jobId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - BatchJobResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/operation/batch-jobs/{jobId} 호출
     * </pre>
     */
    @Operation(summary = "배치 작업 수정")
    @PutMapping("/{jobId}")
    public CommonResponse<BatchJobResponse> updateJob(@PathVariable @Positive Long jobId, @Valid @RequestBody BatchJobSaveRequest request) {
        log.info("[Controller] BatchJobController.updateJob request");
        return CommonResponse.ok(batchJobService.updateJob(jobId, request));
    }

    /**
     * 메소드명 : deleteJob
     * 하는 일  : DELETE /api/operation/batch-jobs/{jobId} 요청을 받아 batchJobService.deleteJob 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param jobId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/operation/batch-jobs/{jobId} 호출
     * </pre>
     */
    @Operation(summary = "배치 작업 삭제")
    @DeleteMapping("/{jobId}")
    public CommonResponse<Void> deleteJob(@PathVariable @Positive Long jobId) {
        log.info("[Controller] BatchJobController.deleteJob request");
        batchJobService.deleteJob(jobId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : requestRun
     * 하는 일  : POST /api/operation/batch-jobs/{jobId}/run-requests 요청을 받아 batchJobService.requestRun 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param jobId 경로 변수
     * @return 공통 응답(CommonResponse) - BatchJobResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/operation/batch-jobs/{jobId}/run-requests 호출
     * </pre>
     */
    @Operation(summary = "배치 실행 상태 확인")
    @GetMapping("/{jobId}/running")
    public CommonResponse<Boolean> isRunning(@PathVariable @Positive Long jobId) {
        log.info("[Controller] BatchJobController.isRunning request");
        return CommonResponse.ok(batchJobService.isRunning(jobId));
    }

    @Operation(summary = "배치 작업 수동 실행 요청 (사용 중인 작업만)")
    @PostMapping("/{jobId}/run-requests")
    public CommonResponse<BatchJobResponse> requestRun(@PathVariable @Positive Long jobId) {
        log.info("[Controller] BatchJobController.requestRun request");
        return CommonResponse.ok(batchJobService.requestRun(jobId));
    }
}

/* ============================================================================
 * [코드 리뷰] 배치 컨트롤러(/api/operation/batch-jobs). 작업 CRUD와 수동 실행 요청.
 * - 사용처: 배치 작업 관리 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
