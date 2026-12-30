package com.ruda.wcp.module.operation.batch.service;

import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.logging.TraceIdFilter;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.operation.batch.BatchErrorCode;
import com.ruda.wcp.module.operation.batch.config.BatchExecutionConfig;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminRequests;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminResponses;
import com.ruda.wcp.module.operation.batch.executor.BatchJobExecutor;
import com.ruda.wcp.module.operation.batch.executor.BatchJobExecutor.BatchExecutionResult;
import com.ruda.wcp.module.operation.batch.mapper.BatchAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.service.BatchLaunchService
 * 프로그램 목적: 배치 작업의 수동 실행·재실행·정기 실행을 시작하고 결과를 이력에 남긴다(이중 실행 방지 포함).
 *  - 업무 설명: 한 트랜잭션에서 작업 행을 잠그고(FOR UPDATE) 실행 중 이력이 없을 때만 RUNNING 행을 만든 뒤 커밋하고,
 *    커밋 후 전용 스레드 풀에서 실제 작업을 돌린다. 요청은 즉시 반환하고 결과는 이력 조회로 확인한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) run 수동 실행  2) restart 재실행(처음부터)  3) runScheduled 정기 실행  4) 결과 반영(성공·실패)
 * 코딩 순서 : ① 시작 트랜잭션(잠금·검증·RUNNING 행) ② 비동기 실행 ③ 결과 트랜잭션
 * -----------------------------------------------------------------------
 * 변경이력
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-OAM_BATCH_MGT)
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@Slf4j
@Transactional(readOnly = true) // 기본은 조회 전용. 실행 시작은 NOT_SUPPORTED + 건별 TransactionTemplate
public class BatchLaunchService {

    private static final String TRIGGER_SCHEDULE = "SCHEDULE";
    private static final String TRIGGER_MANUAL = "MANUAL";
    private static final String TRIGGER_RERUN = "RERUN";
    private static final String ST_SUCCESS = "SUCCESS";
    private static final String ST_FAILED = "FAILED";
    private static final String RESULT_FAIL = "FAIL";
    private static final String SYSTEM_ACTOR = "system";
    private static final int MESSAGE_MAX = 500;

    private final BatchAdminMapper mapper;
    private final BatchExecutorRegistry registry;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final TransactionTemplate tx;
    private final Executor executor;

    public BatchLaunchService(BatchAdminMapper mapper, BatchExecutorRegistry registry, AdministratorChecker administratorChecker,
            HistoryRecorder historyRecorder, TransactionTemplate tx, @Qualifier(BatchExecutionConfig.EXECUTOR_BEAN) Executor executor) {
        this.mapper = mapper;
        this.registry = registry;
        this.administratorChecker = administratorChecker;
        this.historyRecorder = historyRecorder;
        this.tx = tx;
        this.executor = executor;
    }

    /**
     * 메소드명 : run
     * 하는 일  : 수동 실행을 요청한다. 허용 파라미터를 서버에서 다시 검증하고, 이미 실행 중이면 거절한다.
     * <pre>
     *  [1 단계] 관리자 확인 → [2 단계] 작업 행 잠금·실행 프로그램·사용 여부·실행 중 여부·파라미터 검증 → RUNNING 행 + 변경 이력(RUN)
     *  [3 단계] 커밋 후 비동기 실행(결과는 이력 조회로 확인)
     * </pre>
     * @throws BusinessException BAT_001·003·005·009·010, COM_403, COM_500(스레드 풀 포화)
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public BatchAdminResponses.RunAccepted run(Long jobId, BatchAdminRequests.RunRequest req) {
        String loginId = administratorChecker.requireAdministrator();
        return start(jobId, loginId, TRIGGER_MANUAL, req.jobParams(), req.reason(), null, true);
    }

    /**
     * 메소드명 : restart
     * 하는 일  : 실패한 마지막 실행을 같은 파라미터로 처음부터 다시 실행한다(Step 단위 이어서 실행은 지원하지 않는다).
     * @throws BusinessException BAT_011, BAT_012(실패 건이 아니거나 이미 재실행됨·실행 중 건 있음)
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public BatchAdminResponses.RunAccepted restart(Long runId, String reason) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap src = mapper.selectRunDetail(runId).orElseThrow(() -> new BusinessException(BatchErrorCode.RUN_NOT_FOUND));
        if (!"Y".equals(src.getString("canRestart"))) {
            throw new BusinessException(BatchErrorCode.NOT_RESTARTABLE);
        }
        Map<String, String> params = src.getString("jobParamsJson") == null ? Map.of()
                : JsonUtils.fromJson(src.getString("jobParamsJson"), new com.fasterxml.jackson.core.type.TypeReference<java.util.LinkedHashMap<String, String>>() { });
        return start(src.getLong("jobId"), loginId, TRIGGER_RERUN, params, reason, runId, false);
    }

    /**
     * 메소드명 : runScheduled
     * 하는 일  : 정기 실행(BatchScheduleRegistrar 가 호출). 이미 실행 중이거나 중지된 작업이면 조용히 건너뛴다.
     */
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public void runScheduled(Long jobId) {
        try {
            start(jobId, SYSTEM_ACTOR, TRIGGER_SCHEDULE, Map.of(), null, null, false);
        } catch (BusinessException e) {
            log.info("[배치] 정기 실행 건너뜀: jobId={}, code={}", jobId, e.getErrorCode().getCode());
        }
    }

    // ------------------------------------------------------------------ 내부

    private BatchAdminResponses.RunAccepted start(Long jobId, String loginId, String trigger, Map<String, String> params, String reason,
            Long retryOfRunId, boolean validateParams) {
        String traceId = TraceIdFilter.currentTraceId();
        // [1] 작업 행을 잠근 트랜잭션에서 RUNNING 이력을 만들고 → [2] 커밋 후 실행 풀에 넘긴다
        Started started = tx.execute(st -> createRun(jobId, loginId, trigger, params, reason, retryOfRunId, validateParams, traceId));
        submit(started, jobId, loginId);
        return new BatchAdminResponses.RunAccepted(started.runId(), started.jobName(), trigger, "RUNNING", DateTimeUtils.now(), retryOfRunId);
    }

    /** 실행 가능한 작업인지 확인하고 실행 이력을 만든다. 트랜잭션 안에서 호출한다. */
    private Started createRun(Long jobId, String loginId, String trigger, Map<String, String> params, String reason,
            Long retryOfRunId, boolean validateParams, String traceId) {
        CamelHashMap job = mapper.selectJobForUpdate(jobId).orElseThrow(() -> new BusinessException(BatchErrorCode.JOB_NOT_FOUND));
        String jobName = job.getString("jobName");
        BatchJobExecutor exec = registry.find(jobName).orElseThrow(() -> new BusinessException(BatchErrorCode.JOB_NOT_REGISTERED));
        if (!"Y".equals(job.getString("useYn"))) {
            throw new BusinessException(BatchErrorCode.JOB_NOT_RUNNABLE);
        }
        if (mapper.selectRunningRun(jobId).isPresent()) {
            throw new BusinessException(BatchErrorCode.JOB_ALREADY_RUNNING);
        }
        Map<String, String> effective = validateParams
                ? BatchParamSupport.validate(BatchParamSupport.fromJson(job.getString("paramSchemaJson")), params) : params;
        String paramsJson = effective.isEmpty() ? null : JsonUtils.toJson(effective);
        CamelHashMap row = new CamelHashMap().set("jobId", jobId).set("triggerTypeCode", trigger)
                .set("jobParamsJson", paramsJson).set("reason", reason)
                .set("retryOfRunId", retryOfRunId).set("traceId", traceId).set("loginId", loginId);
        mapper.insertRun(row);
        Long runId = row.getLong("runId");
        if (!TRIGGER_SCHEDULE.equals(trigger)) { // 정기 실행은 매번 사람이 시킨 것이 아니므로 변경 이력은 수동·재실행만 남긴다
            historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BATCH_RUN, String.valueOf(runId), jobName, runId,
                    TRIGGER_MANUAL.equals(trigger) ? "RUN" : "RERUN", retryOfRunId == null ? null : String.valueOf(retryOfRunId),
                    paramsJson, reason);
        }
        return new Started(runId, jobName, exec, effective);
    }

    /** 실행 풀에 작업을 넘긴다. */
    private void submit(Started started, Long jobId, String loginId) {
        try {
            executor.execute(() -> execute(started, jobId, loginId));
        } catch (RejectedExecutionException e) { // 풀이 가득 차면 RUNNING 행이 고착되지 않게 바로 실패 처리
            finish(started.runId(), jobId, ST_FAILED, "실행 대기열이 가득 차 시작하지 못했습니다. 잠시 후 다시 실행해 주세요.", null, loginId);
            throw new BusinessException(BatchErrorCode.JOB_ALREADY_RUNNING);
        }
    }

    /** 전용 스레드에서 실행하고 결과를 반영한다. 예외 원문은 저장하지 않고 종류만 남긴다(SQL·개인정보 노출 방지). */
    private void execute(Started s, Long jobId, String loginId) {
        try {
            BatchExecutionResult r = s.executor().execute(s.params(), loginId);
            finish(s.runId(), jobId, ST_SUCCESS, r.message(), r, loginId);
        } catch (RuntimeException e) {
            log.warn("[배치] 실행 실패: runId={}, job={}, errorType={}", s.runId(), s.jobName(), e.getClass().getSimpleName());
            finish(s.runId(), jobId, ST_FAILED, "실행 중 오류가 발생했습니다(" + e.getClass().getSimpleName() + "). 서버 로그를 확인해 주세요.", null, loginId);
        }
    }

    private void finish(Long runId, Long jobId, String status, String message, BatchExecutionResult r, String loginId) {
        String msg = message == null ? null : message.length() > MESSAGE_MAX ? message.substring(0, MESSAGE_MAX) : message;
        tx.executeWithoutResult(st -> {
            mapper.updateRunResult(runId, status, msg, r == null ? null : r.readCnt(), r == null ? null : r.writeCnt(),
                    r == null ? null : r.skipCnt(), loginId);
            mapper.updateJobLastResult(jobId, ST_SUCCESS.equals(status) ? ST_SUCCESS : RESULT_FAIL);
        });
    }

    private record Started(Long runId, String jobName, BatchJobExecutor executor, Map<String, String> params) {
    }
}

/* ============================================================================
 * [코드 리뷰] 배치 실행 서비스.
 * - 기능: 행 잠금 기반 이중 실행 방지, 비동기 실행, 결과·실패 기록. 데이터 흐름: 요청 → 잠금·검증·RUNNING 행(커밋) → 스레드 풀 실행 → 결과 UPDATE.
 * - 보안: 서버에서 관리자·허용 파라미터를 다시 검증하고, 실패 메시지에는 예외 원문을 담지 않는다.
 * - 개선점: TODO:[개선안] 서버 비정상 종료로 RUNNING 이 남은 행의 정리(재기동 시 판정·수동 폐기)는 정책 확정 후 추가한다 [확인 필요].
 *          TODO:[개선안] Step 단위 재시작·중지는 Spring Batch(JobOperator) 도입 승인 후 구현한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) SELECT ... FOR UPDATE: 같은 행을 잡으려는 다른 요청은 앞 트랜잭션이 끝날 때까지 기다리므로, 동시에 눌러도 실행 행은 하나만 만들어진다.
 * 2) 커밋 후 비동기 실행: DB 트랜잭션 안에서 오래 걸리는 작업을 돌리지 않고, 기록만 먼저 확정한 뒤 별도 스레드가 작업을 수행한다.
 * ============================================================================
 */
