package com.ruda.wcp.module.operation.batch.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminRequests;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.mapper.BatchAdminMapper
 * 프로그램 목적: 배치스케줄 관리(OAM_BATCH_MGT) 데이터 접근. SQL 호출만 하고 업무 판단은 Service 가 한다.
 * 연결 XML  : resources/mapper/operation/batch/BatchAdminMapper.xml
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface BatchAdminMapper {

    /** 작업 목록(작업별 최신 실행 1건 조인) */
    List<CamelHashMap> selectJobList(@Param("c") BatchAdminRequests.JobSearch c);

    /** 작업 목록 건수 */
    long countJobList(@Param("c") BatchAdminRequests.JobSearch c);

    /** 칩 건수(검색 조건과 무관) */
    Optional<CamelHashMap> selectJobCounts();

    /** 작업 단건 */
    Optional<CamelHashMap> selectJobDetail(@Param("jobId") Long jobId);

    /** 실행·재실행 직전 행 잠금(FOR UPDATE) */
    Optional<CamelHashMap> selectJobForUpdate(@Param("jobId") Long jobId);

    /** 등록된 작업명 전체(등록 가능 목록 계산용) */
    List<String> selectJobNames();

    /** 정기 실행 대상(사용 중이며 cron 있음) */
    List<CamelHashMap> selectActiveSchedules();

    /** 작업 등록 - row 에 jobId 가 채워진다 */
    int insertJob(@Param("row") CamelHashMap row);

    /** 작업 수정 - version 불일치면 0건 */
    int updateJob(@Param("jobId") Long jobId, @Param("row") CamelHashMap row, @Param("version") int version);

    /** 실행 중(RUNNING) 이력 최신 1건 */
    Optional<CamelHashMap> selectRunningRun(@Param("jobId") Long jobId);

    /** 실행 이력 등록(RUNNING) - row 에 runId 가 채워진다 */
    int insertRun(@Param("row") CamelHashMap row);

    /** 실행 결과 반영(RUNNING 인 행만) */
    int updateRunResult(@Param("runId") Long runId, @Param("statusCode") String statusCode, @Param("message") String message,
            @Param("readCnt") Integer readCnt, @Param("writeCnt") Integer writeCnt, @Param("skipCnt") Integer skipCnt,
            @Param("updatedBy") String updatedBy);

    /** 작업의 최근 실행 결과 반영 */
    int updateJobLastResult(@Param("jobId") Long jobId, @Param("resultCode") String resultCode);

    /** 실행 이력 목록 */
    List<CamelHashMap> selectRunList(@Param("jobId") Long jobId, @Param("c") BatchAdminRequests.RunSearch c,
            @Param("fromDt") LocalDateTime fromDt, @Param("toExcl") LocalDateTime toExcl);

    /** 실행 이력 건수 */
    long countRunList(@Param("jobId") Long jobId, @Param("c") BatchAdminRequests.RunSearch c,
            @Param("fromDt") LocalDateTime fromDt, @Param("toExcl") LocalDateTime toExcl);

    /** 실행 중 건수(작업 단위) */
    long countRunning(@Param("jobId") Long jobId);

    /** 실행 단건(작업 코드 포함, 재실행 가능 여부 계산 포함) */
    Optional<CamelHashMap> selectRunDetail(@Param("runId") Long runId);
}
