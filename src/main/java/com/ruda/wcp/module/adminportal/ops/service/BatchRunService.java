package com.ruda.wcp.module.adminportal.ops.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.adminportal.AdminPortalErrorCode;
import com.ruda.wcp.module.adminportal.ops.dto.OpsDtos;
import com.ruda.wcp.module.adminportal.ops.mapper.AdminOpsMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.ops.service.BatchRunService
 * 프로그램 목적: 관리자 포털 "배치 운영" — 배치 실행 이력 조회와 실패 건 재처리 요청을 처리한다.
 *  - 업무 설명: 실행 이력(tb_batch_run)은 배치 실행기가 남기는 기록이다. 관리자는 실패(FAILED) 건에 대해 재처리를 요청할 수 있으며,
 *               요청은 RETRY_REQUESTED 이력으로 남고 배치 작업의 실행 요청 시각(run_requested_at)이 갱신된다. 실제 실행은 배치 실행기가 한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 실행 이력 조회(작업·상태)  2) 실패 건 재처리 요청(중복 요청 방지)
 * 코딩 순서 : ① 최고관리자 확인 → ② 실행 이력 행 잠금 조회 → ③ 실패 상태·중복 요청 확인 → ④ 재처리 이력 등록 → ⑤ 작업 실행 요청 시각 기록
 *  - 책임      : 배치 재처리 요청 규칙 (SQL 은 AdminOpsMapper). 작업 등록·수동 실행은 기존 BatchJobService 가 맡는다.
 *  - 허용 의존 : global, shared.auth, module.adminportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class BatchRunService {

    private static final String STATUS_FAILED = "FAILED";

    private final AdminOpsMapper mapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getRuns
     * 하는 일  : 배치 실행 이력을 최근 시작순으로 조회한다. 작업·상태로 좁힐 수 있고, 각 건의 재처리 요청 여부를 함께 돌려준다.
     * <pre>[사용처] AdminOpsController.getBatchRuns</pre>
     */
    public PageResponse<OpsDtos.Run> getRuns(OpsDtos.RunSearch condition) {
        administratorChecker.requireAdministrator();
        long total = mapper.countRuns(condition);
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        return PageResponse.of(mapper.selectRuns(condition).stream().map(OpsDtos.Run::from).toList(), total, condition);
    }

    /**
     * 메소드명 : requestRetry
     * 하는 일  : 실패한 실행 이력에 대한 재처리를 요청한다. 같은 건에 이미 요청이 있으면 거부한다.
     * @throws BusinessException ADP_007 이력 없음, ADP_010 실패 건이 아니거나 이미 요청됨·작업 사용 중지
     * <pre>[사용처] AdminOpsController.retryBatchRun</pre>
     */
    @Transactional
    public void requestRetry(Long runId) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap run = mapper.lockRun(runId);
        if (run == null) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        if (!STATUS_FAILED.equals(run.getString("statusCode")) || mapper.countRetryRequests(runId) > 0) {
            throw new BusinessException(AdminPortalErrorCode.RUN_NOT_RETRYABLE);
        }
        Long jobId = run.getLong("jobId");
        // 작업이 사용 중지(use_yn = N)면 실행 요청을 받지 않는다 → 영향 행 0
        if (mapper.requestJobRun(jobId, loginId) == 0) {
            throw new BusinessException(AdminPortalErrorCode.RUN_NOT_RETRYABLE);
        }
        mapper.insertRetryRun(new CamelHashMap().set("jobId", jobId).set("retryOfRunId", runId).set("loginId", loginId));
        log.info("[배치] 재실행 요청 접수: jobId={}, retryOfRunId={}", jobId, runId);
    }
}

/* ============================================================================
 * [코드 리뷰] 배치 실행 이력 서비스. 데이터 흐름: Controller → 최고관리자 확인 → 이력 행 잠금 → 실패·중복 검사 → 재처리 이력 등록 + 작업 요청 시각 기록.
 * - 보안 관련: 서버 인가, 행 잠금으로 같은 실패 건의 중복 재처리 방지 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 재처리 결과(성공·실패)로 RETRY_REQUESTED 이력을 갱신하는 일은 배치 실행기가 해야 한다(실행기 구현 시 연동).
 *
 * [초보자 핵심 개념 2가지]
 * 1) 요청과 실행 분리: 화면은 "다시 실행해 달라"는 기록만 남기고, 실제 작업은 별도 실행기가 처리해 화면 응답이 지연되지 않는다.
 * 2) 행 잠금(FOR UPDATE): 두 관리자가 같은 실패 건을 동시에 재처리 요청해도 하나씩 순서대로 처리되어 중복이 생기지 않는다.
 * ============================================================================
 */
