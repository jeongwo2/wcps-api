package com.ruda.wcp.module.operation.batch.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.operation.batch.BatchErrorCode;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminRequests;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminRequests.JobSave;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminResponses;
import com.ruda.wcp.module.operation.batch.mapper.BatchAdminMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.HistoryRecorder;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.service.BatchAdminService
 * 프로그램 목적: 배치스케줄 관리(OAM_BATCH_MGT)의 조회(작업·이력·cron 미리보기)와 작업 등록·수정(스케줄 변경)
 *  - 업무 설명: 최고관리자만 접근한다. 삭제는 없고(use_yn=N 으로 중지), 변경은 사유와 함께 기준정보 변경 이력에 남긴다.
 *    실행·재실행은 BatchLaunchService 가 맡는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록(직전결과·다음 실행)·상세  2) 저장 검증(cron·허용 파라미터·등록 가능 작업)  3) 실행 이력 조회
 * 코딩 순서 : ① 조회 ② cron 미리보기·등록 가능 목록 ③ 저장(낙관적 잠금) ④ 이력 조회
 * -----------------------------------------------------------------------
 * 변경이력
 * 2026.12.15  WCPS    최초작성 (설계서 SDS-OAM_BATCH_MGT)
 * ============================================================================
 */
@Service // 업무 로직 Bean 등록
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용. 저장 메서드만 @Transactional
public class BatchAdminService {

    private static final String YES = "Y";
    private static final String NO = "N";
    private static final String ST_RUNNING = "RUNNING";
    private static final int PREVIEW_COUNT = 3;
    private static final int DEFAULT_PERIOD_DAYS = 30;
    private static final int LOG_CUT = 500;

    private final BatchAdminMapper mapper;
    private final BatchExecutorRegistry registry;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;
    private final ApplicationEventPublisher eventPublisher;

    // ================================================================== ① 조회

    /**
     * 메소드명 : getJobs
     * 하는 일  : 작업 목록과 칩 건수를 돌려준다. 다음 실행·한글 해석은 저장하지 않고 조회 시 계산한다.
     * @param c 검색 조건
     * @return 목록·전체 건수·칩 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] BatchAdminController.getJobs
     * </pre>
     */
    public BatchAdminResponses.JobList getJobs(BatchAdminRequests.JobSearch c) {
        administratorChecker.requireAdministrator();
        long total = mapper.countJobList(c);
        LocalDateTime now = DateTimeUtils.now();
        List<BatchAdminResponses.JobRow> rows = total == 0 ? List.of() : mapper.selectJobList(c).stream().map(m -> toRow(m, now)).toList();
        CamelHashMap s = mapper.selectJobCounts().orElseGet(CamelHashMap::new);
        return new BatchAdminResponses.JobList(rows, total,
                new BatchAdminResponses.JobCounts(s.getLong("active", 0), s.getLong("inactive", 0), s.getLong("lastFailed", 0), s.getLong("running", 0)));
    }

    /**
     * 메소드명 : getJob
     * 하는 일  : 작업 단건(허용 파라미터·version 포함). 스케줄 수정 팝업이 최신 값을 읽을 때 쓴다.
     * @throws BusinessException BAT_001
     */
    public BatchAdminResponses.JobDetail getJob(Long jobId) {
        administratorChecker.requireAdministrator();
        CamelHashMap m = mapper.selectJobDetail(jobId).orElseThrow(() -> new BusinessException(BatchErrorCode.JOB_NOT_FOUND));
        String cron = m.getString("cronExpr");
        return new BatchAdminResponses.JobDetail(jobId, m.getString("jobName"), displayName(m), m.getString("bizGroupCode"), cron,
                BatchCronSupport.describe(cron), m.getString("useYn"), m.getString("manualRunYn"), yn(registry.isRegistered(m.getString("jobName"))),
                m.getString("jobDesc"), BatchParamSupport.fromJson(m.getString("paramSchemaJson")), m.getString("updatedBy"),
                m.getLocalDateTime("updatedAt"), java.util.Objects.requireNonNullElse(m.getInteger("version"), 0));
    }

    // ================================================================== ② cron 미리보기 · 등록 가능 목록

    /**
     * 메소드명 : previewCron
     * 하는 일  : cron 식을 검증하고 한글 해석과 다음 3회 실행 시각을 돌려준다(저장 없음).
     * @throws BusinessException BAT_007(형식), BAT_008(5분 미만 간격)
     */
    public BatchAdminResponses.CronPreview previewCron(String cronExpr) {
        administratorChecker.requireAdministrator();
        BatchCronSupport.validate(cronExpr);
        return new BatchAdminResponses.CronPreview(true, BatchCronSupport.describe(cronExpr),
                BatchCronSupport.nextTimes(cronExpr, DateTimeUtils.now(), PREVIEW_COUNT), BatchCronSupport.minIntervalMin(cronExpr));
    }

    /** 서버에 실행 프로그램이 있는 작업명과 등록 여부 */
    public List<BatchAdminResponses.RegistryRow> getRegistry() {
        administratorChecker.requireAdministrator();
        List<String> registered = mapper.selectJobNames();
        return registry.names().stream().map(n -> new BatchAdminResponses.RegistryRow(n, yn(registered.contains(n)))).toList();
    }

    // ================================================================== ③ 저장

    /**
     * 메소드명 : saveJob
     * 하는 일  : 작업을 등록(jobId=null)하거나 스케줄·설정을 수정한다.
     * <pre>
     *  [1 단계] 관리자 확인 → cron·허용 파라미터 검증(DB 접근 전에 거절)
     *  [2 단계] 등록: 실행 프로그램 존재·중복 확인 후 INSERT / 수정: 행 잠금 후 version 조건 UPDATE(0건이면 충돌)
     *  [3 단계] 사유와 변경 전·후(허용 필드만)를 변경 이력에 기록, 커밋 후 스케줄 재등록 이벤트 발행
     * </pre>
     * @param jobId null 이면 등록
     * @param req 저장 요청
     * @return 작업 ID와 새 version
     * @throws BusinessException BAT_007·008·010·013, BAT_001, BAT_002, COM_400, COM_409
     */
    @Transactional
    public BatchAdminResponses.SaveResult saveJob(Long jobId, JobSave req) {
        String loginId = administratorChecker.requireAdministrator();
        boolean hasCron = req.cronExpr() != null && !req.cronExpr().isBlank();
        String cron = hasCron ? req.cronExpr().trim().replaceAll("\\s+", " ") : null;
        if (hasCron) {
            BatchCronSupport.validate(cron);
        }
        String schemaJson = BatchParamSupport.toJson(req.paramSchema());
        CamelHashMap row = new CamelHashMap().set("jobNm", req.jobNm().trim()).set("bizGroupCode", req.bizGroupCode())
                .set("cronExpr", cron).set("useYn", hasCron ? req.useYn() : NO) // cron 이 없으면 정기 실행이 없으므로 스케줄은 중지로 저장
                .set("manualRunYn", req.manualRunYn()).set("paramSchemaJson", schemaJson).set("description", blankToNull(req.description()))
                .set("loginId", loginId);
        if (jobId == null) {
            return createJob(req, row);
        }
        return updateJob(jobId, req, row);
    }

    private BatchAdminResponses.SaveResult createJob(JobSave req, CamelHashMap row) {
        String jobName = req.jobName();
        if (jobName == null || jobName.isBlank()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (!registry.isRegistered(jobName)) {
            throw new BusinessException(BatchErrorCode.JOB_NOT_REGISTERED);
        }
        if (mapper.selectJobNames().contains(jobName)) {
            throw new BusinessException(BatchErrorCode.JOB_DUPLICATED);
        }
        row.set("jobName", jobName);
        try {
            mapper.insertJob(row);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(BatchErrorCode.JOB_DUPLICATED); // 동시 등록 경합: 유니크 제약이 최종 방어선
        }
        Long id = row.getLong("jobId");
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BATCH_JOB, jobName, row.getString("jobNm"), id, HistoryRecorder.MASTER_CREATE,
                null, auditJson(row), req.reason());
        eventPublisher.publishEvent(new BatchJobChangedEvent(id));
        return new BatchAdminResponses.SaveResult(id, 0);
    }

    private BatchAdminResponses.SaveResult updateJob(Long jobId, JobSave req, CamelHashMap row) {
        if (req.version() == null) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        CamelHashMap cur = mapper.selectJobForUpdate(jobId).orElseThrow(() -> new BusinessException(BatchErrorCode.JOB_NOT_FOUND));
        if (mapper.updateJob(jobId, row, req.version()) == 0) {
            throw new BusinessException(CommonErrorCode.CONFLICT); // 다른 관리자가 먼저 수정함
        }
        historyRecorder.recordMasterChange(HistoryRecorder.TARGET_BATCH_JOB, cur.getString("jobName"), row.getString("jobNm"), jobId,
                HistoryRecorder.MASTER_UPDATE, auditJson(cur), auditJson(row), req.reason());
        eventPublisher.publishEvent(new BatchJobChangedEvent(jobId));
        return new BatchAdminResponses.SaveResult(jobId, req.version() + 1);
    }

    // ================================================================== ④ 실행 이력

    /**
     * 메소드명 : getRuns
     * 하는 일  : 작업의 실행 이력을 최신순으로 조회한다. 기간 기본 최근 30일, 최대 90일.
     * @throws BusinessException BAT_001, COM_400(기간 역전·초과)
     */
    public BatchAdminResponses.RunList getRuns(Long jobId, BatchAdminRequests.RunSearch c) {
        administratorChecker.requireAdministrator();
        mapper.selectJobDetail(jobId).orElseThrow(() -> new BusinessException(BatchErrorCode.JOB_NOT_FOUND));
        LocalDate to = c.getTo() != null ? c.getTo() : DateTimeUtils.today();
        LocalDate from = c.getFrom() != null ? c.getFrom() : to.minusDays(DEFAULT_PERIOD_DAYS - 1L);
        if (!DateTimeUtils.isValidPeriod(from, to, BatchAdminRequests.MAX_PERIOD_DAYS)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toExcl = to.plusDays(1).atStartOfDay();
        long total = mapper.countRunList(jobId, c, fromDt, toExcl);
        LocalDateTime now = DateTimeUtils.now();
        List<BatchAdminResponses.RunRow> rows = total == 0 ? List.of()
                : mapper.selectRunList(jobId, c, fromDt, toExcl).stream().map(m -> toRunRow(m, now)).toList();
        return new BatchAdminResponses.RunList(rows, total, mapper.countRunning(jobId));
    }

    /**
     * 메소드명 : getRunDetail
     * 하는 일  : 실행 1건의 파라미터·결과 메시지·추적ID. Step 단위 기록은 없어 steps 는 빈 목록이다.
     * @throws BusinessException BAT_011
     */
    public BatchAdminResponses.RunDetail getRunDetail(Long runId) {
        administratorChecker.requireAdministrator();
        CamelHashMap m = mapper.selectRunDetail(runId).orElseThrow(() -> new BusinessException(BatchErrorCode.RUN_NOT_FOUND));
        return new BatchAdminResponses.RunDetail(toRunRow(m, DateTimeUtils.now()), m.getString("jobName"), paramsOf(m.getString("jobParamsJson")),
                List.of(), "FAILED".equals(m.getString("statusCode")) ? m.getString("message") : null, m.getString("reason"), m.getString("traceId"));
    }

    // ================================================================== 변환 도우미

    private BatchAdminResponses.JobRow toRow(CamelHashMap m, LocalDateTime now) {
        String cron = m.getString("cronExpr");
        boolean registered = registry.isRegistered(m.getString("jobName"));
        boolean active = YES.equals(m.getString("useYn"));
        String last = m.getString("lastStatusCode");
        LocalDateTime next = active && cron != null ? BatchCronSupport.nextTimes(cron, now, 1).stream().findFirst().orElse(null) : null;
        return new BatchAdminResponses.JobRow(m.getLong("jobId"), m.getString("jobName"), displayName(m), m.getString("bizGroupCode"), cron,
                BatchCronSupport.describe(cron), next, m.getString("useYn"), m.getString("manualRunYn"), yn(registered), last,
                m.getLocalDateTime("lastStartedAt"), active && registered && !ST_RUNNING.equals(last));
    }

    private static BatchAdminResponses.RunRow toRunRow(CamelHashMap m, LocalDateTime now) {
        LocalDateTime started = m.getLocalDateTime("startedAt");
        LocalDateTime ended = m.getLocalDateTime("finishedAt");
        long sec = started == null ? 0 : java.time.Duration.between(started, ended != null ? ended : now).getSeconds();
        return new BatchAdminResponses.RunRow(m.getLong("runId"), m.getString("triggerTypeCode"), m.getString("jobParamsJson"), started, ended,
                Math.max(sec, 0), m.getString("statusCode"), m.getInteger("readCnt"), m.getInteger("writeCnt"), m.getInteger("skipCnt"),
                m.getString("requestedBy"), m.getLong("retryOfRunId"), YES.equals(m.getString("canRestart")));
    }

    /** 표시명이 없으면(과거 시드) 설명, 그것도 없으면 작업명 */
    private static String displayName(CamelHashMap m) {
        String nm = m.getString("jobNm");
        if (nm != null && !nm.isBlank()) {
            return nm;
        }
        String desc = m.getString("jobDesc");
        return desc != null && !desc.isBlank() ? desc : m.getString("jobName");
    }

    /** 변경 이력에는 허용 필드만 담는다(사유·작업자는 별도 컬럼). */
    private static String auditJson(CamelHashMap m) {
        Map<String, Object> a = new LinkedHashMap<>();
        a.put("job_nm", m.getString("jobNm"));
        a.put("cron_expr", m.getString("cronExpr"));
        a.put("use_yn", m.getString("useYn"));
        a.put("manual_run_yn", m.getString("manualRunYn"));
        a.put("param_schema", m.getString("paramSchemaJson"));
        String json = JsonUtils.toJson(a);
        return json.length() > LOG_CUT ? json.substring(0, LOG_CUT) : json;
    }

    private static Map<String, String> paramsOf(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        return JsonUtils.fromJson(json, new com.fasterxml.jackson.core.type.TypeReference<LinkedHashMap<String, String>>() { });
    }

    private static String yn(boolean v) {
        return v ? YES : NO;
    }

    private static String blankToNull(String v) {
        return v == null || v.isBlank() ? null : v.trim();
    }
}

/* ============================================================================
 * [코드 리뷰] 배치스케줄 관리 조회·저장 서비스.
 * - 기능: 작업 목록(직전결과·다음 실행 계산), 저장 검증(cron·허용 파라미터), 낙관적 잠금 수정, 실행 이력 조회.
 * - 데이터 흐름: Controller → 관리자 확인 → 검증 → Mapper → 변경 이력 → 커밋 후 스케줄 재등록 이벤트.
 * - 개선점: TODO:[개선안] Step 단위 기록(steps)은 Spring Batch 도입 승인 후 메타 테이블 조회로 채운다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 낙관적 잠금: 화면이 읽은 version 을 UPDATE 조건에 넣어, 그 사이 다른 사람이 바꿨으면 0건이 되어 충돌(409)로 알린다.
 * 2) 계산값은 저장하지 않기: 한글 해석·다음 실행 시각은 cron 에서 언제든 계산되므로 컬럼으로 두면 값이 어긋날 수 있다.
 * ============================================================================
 */
