package com.ruda.wcp.module.operation.batch.service;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Propagation;
import java.util.HashMap;
import java.util.Map;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.operation.batch.BatchErrorCode;
import com.ruda.wcp.module.operation.batch.dto.request.BatchJobSaveRequest;
import com.ruda.wcp.module.operation.batch.dto.request.BatchJobSearchRequest;
import com.ruda.wcp.module.operation.batch.dto.response.BatchJobResponse;
import com.ruda.wcp.module.operation.batch.mapper.BatchJobMapper;
import com.ruda.wcp.module.operation.batch.model.BatchJob;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.module.auth.service.AccountRequestService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.ruda.wcp.global.validation.YesNo;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.service.BatchJobService
 * 프로그램 목적: 배치 작업 관리와 수동 실행 요청
 *  - 업무 설명: 최고관리자만 접근한다. 이 서비스는 스케줄 정의·수동 실행 요청만 관리하고, 실제 실행은 배치 실행기(별도)가 담당한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BatchJobService {

    private static final String ACCOUNT_PURGE_JOB = "ACCOUNT_REQUEST_PURGE";
    private static final String HOLIDAY_SYNC_JOB = "JOB_CMN_HOLIDAY_SYNC";

    private final BatchJobMapper batchJobMapper;
    private final AdministratorChecker administratorChecker;
    private final AccountRequestService accountRequestService;
    private final PlatformTransactionManager transactionManager;
    private final HolidaySyncService holidaySyncService;

    /** 사전 조회는 안내용이며 실제 기동 시에도 원자적으로 중복을 검사한다. */
    public boolean isRunning(Long jobId) {
        administratorChecker.requireAdministrator();
        BatchJob job = findJob(jobId);
        return job.getRunRequestedAt() != null || batchJobMapper.countRunning(jobId) > 0;
    }

    /**
     * 메소드명 : getJobs
     * 하는 일  : 배치 작업 목록을 검색·페이징 조회한다. 0건이면 목록 쿼리를 생략한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] BatchJobController.getJobs
     * </pre>
     */
    public PageResponse<BatchJobResponse> getJobs(BatchJobSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = batchJobMapper.countJobList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<BatchJobResponse> content = batchJobMapper.selectJobList(condition).stream().map(BatchJobResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : createJob
     * 하는 일  : 배치 작업을 등록한다. 작업명 필수와 중복을 확인한다.
     * @param request 작업 등록 요청
     * @return 등록된 작업
     * @throws BusinessException COM_400, JOB_DUPLICATED, COM_403
     * <pre>
     *  [사용처] BatchJobController.createJob
     * </pre>
     */
    @Transactional
    public BatchJobResponse createJob(BatchJobSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (StringUtils.isBlank(request.getJobName())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (batchJobMapper.countJobByName(request.getJobName()) > 0) {
            throw new BusinessException(BatchErrorCode.JOB_DUPLICATED);
        }
        BatchJob job = request.toModel(null);
        job.markCreatedBy(loginId);
        batchJobMapper.insertJob(job);
        log.info("[배치] 작업 등록 완료: jobId={}", job.getJobId());
        return BatchJobResponse.from(findJob(job.getJobId()));
    }

    /**
     * 메소드명 : updateJob
     * 하는 일  : 배치 작업을 수정한다. 작업명은 업무 키라 변경하지 않는다.
     * @param jobId 작업 PK
     * @param request 작업 수정 요청
     * @return 수정된 작업
     * @throws BusinessException JOB_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] BatchJobController.updateJob
     * </pre>
     */
    @Transactional
    public BatchJobResponse updateJob(Long jobId, BatchJobSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findJob(jobId);
        BatchJob job = request.toModel(jobId);
        job.markUpdatedBy(loginId);
        batchJobMapper.updateJob(job); // 작업명은 업무 키라 변경하지 않는다
        log.info("[배치] 작업 수정 완료: jobId={}", jobId);
        return BatchJobResponse.from(findJob(jobId));
    }

    /**
     * 메소드명 : deleteJob
     * 하는 일  : 배치 작업을 삭제한다. 삭제된 행이 없으면 대상이 없는 것으로 본다.
     * @param jobId 작업 PK
     * @throws BusinessException JOB_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] BatchJobController.deleteJob
     * </pre>
     */
    @Transactional
    public void deleteJob(Long jobId) {
        administratorChecker.requireAdministrator();
        if (batchJobMapper.deleteJob(jobId) == 0) {
            findJob(jobId);
            throw new BusinessException(BatchErrorCode.JOB_NOT_DELETABLE);
        }
        log.info("[배치] 작업 삭제 완료: jobId={}", jobId);
    }

    /**
     * 메소드명 : requestRun
     * 하는 일  : 수동 실행을 요청한다(요청 일시 기록). 실제 실행은 배치 실행기가 요청 일시를 보고 처리한 뒤 최근 실행 결과를 기록한다
     * @throws BusinessException 대상 없음(BAT_001), 미사용 작업(BAT_003)
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED) // 실행 기록을 단계별로 바로 커밋해야 하므로 바깥 트랜잭션을 쓰지 않는다
    public BatchJobResponse requestRun(Long jobId) {
        String loginId = administratorChecker.requireAdministrator();
        BatchJob job = findJob(jobId);
        requireRunnable(job);
        TransactionTemplate tx = newTransaction();
        Long runId = startRun(tx, jobId, job.getJobName(), loginId);
        if (HOLIDAY_SYNC_JOB.equals(job.getJobName())) {
            runHolidaySyncInBackground(tx, jobId, runId, loginId); // 오래 걸리므로 화면은 기다리지 않는다
        } else {
            runAccountPurge(tx, jobId, runId);
        }
        return BatchJobResponse.from(findJob(jobId));
    }

    /** 구현된 작업이고 사용 중일 때만 실행할 수 있다. */
    private void requireRunnable(BatchJob job) {
        if (!ACCOUNT_PURGE_JOB.equals(job.getJobName()) && !HOLIDAY_SYNC_JOB.equals(job.getJobName())) {
            throw new BusinessException(BatchErrorCode.JOB_NOT_IMPLEMENTED);
        }
        if (!YesNo.Y.equals(job.getUseYn())) {
            throw new BusinessException(BatchErrorCode.JOB_NOT_RUNNABLE);
        }
    }

    /** 단계마다 따로 커밋하는 트랜잭션. */
    private TransactionTemplate newTransaction() {
        TransactionTemplate tx = new TransactionTemplate(transactionManager);
        tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        return tx;
    }

    /** 다른 실행이 없을 때만 작업을 점유하고 실행 이력을 남긴다. 반환값은 실행 이력 ID. */
    private Long startRun(TransactionTemplate tx, Long jobId, String jobName, String loginId) {
        Map<String, Object> run = new HashMap<>();
        run.put("jobId", jobId);
        run.put("user", loginId);
        tx.executeWithoutResult(status -> {
            if (batchJobMapper.claimRun(jobId, loginId) != 1) {
                throw new BusinessException(BatchErrorCode.JOB_ALREADY_RUNNING);
            }
            batchJobMapper.insertRun(run);
            if (HOLIDAY_SYNC_JOB.equals(jobName)) {
                batchJobMapper.insertRunAudit(jobId, jobName, loginId);
            }
        });
        return ((Number) run.get("runId")).longValue();
    }

    /** 공휴일 동기화는 백그라운드에서 실행하고, 결과는 실행 이력에 기록한다. */
    private void runHolidaySyncInBackground(TransactionTemplate tx, Long jobId, Long runId, String loginId) {
        java.util.concurrent.CompletableFuture.runAsync(() -> {
            try {
                String message = holidaySyncService.synchronize(loginId);
                finishRun(tx, jobId, runId, "SUCCESS", "SUCCESS", message);
            } catch (RuntimeException error) {
                log.warn("Holiday synchronization failed: runId={}, errorType={}", runId, error.getClass().getSimpleName());
                finishRun(tx, jobId, runId, "FAILED", "FAIL", "공휴일 동기화 실패: API 설정 및 서버 연결을 확인해 주세요.");
            }
        });
    }

    /** 계정 요청 정리는 요청 안에서 바로 실행한다. 실패하면 이력을 남기고 예외를 다시 던진다. */
    private void runAccountPurge(TransactionTemplate tx, Long jobId, Long runId) {
        try {
            accountRequestService.purgeExpiredRequests();
            finishRun(tx, jobId, runId, "SUCCESS", "SUCCESS", "완료된 계정 요청 보존기간 정리 완료");
        } catch (RuntimeException error) {
            finishRun(tx, jobId, runId, "FAILED", "FAIL", "계정 요청 정리 실패");
            throw error;
        }
    }

    /** 실행 이력과 작업의 최근 결과를 함께 기록한다(두 컬럼의 실패 코드 값이 다르다: FAILED / FAIL). */
    private void finishRun(TransactionTemplate tx, Long jobId, Long runId, String runStatus, String jobStatus, String message) {
        tx.executeWithoutResult(status -> {
            batchJobMapper.finishRun(runId, runStatus, message);
            batchJobMapper.finishJob(jobId, jobStatus);
        });
    }

    /**
     * 메소드명 : findJob
     * 하는 일  : 배치 작업 1건을 조회하고 없으면 예외를 던진다.
     * @param jobId 작업 PK
     * @return 작업
     * @throws BusinessException JOB_NOT_FOUND
     * <pre>
     *  [사용처] create·update 후 응답 조립
     * </pre>
     */
    private BatchJob findJob(Long jobId) {
        return batchJobMapper.selectJob(jobId).orElseThrow(() -> new BusinessException(BatchErrorCode.JOB_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰] 배치 작업 관리 서비스. 데이터 흐름: 관리자 확인 → 작업 정의 저장 / 수동 실행은 요청만 기록(실제 실행은 배치 실행기).
 * - 이 서비스는 실행하지 않는다. 실행 상태 전이는 실행기가 갱신한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 요청과 실행 분리: 화면은 "실행 요청"만 남기고 별도 프로세스가 실제 작업을 수행해 응답 지연을 막는다.
 * 2) 조건부 UPDATE: 사용 중인 작업만 요청을 받도록 SQL 조건으로 걸러내고, 영향 행이 0 이면 미사용으로 본다.
 * ============================================================================
 */
