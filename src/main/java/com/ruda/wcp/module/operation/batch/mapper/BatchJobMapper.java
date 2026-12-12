package com.ruda.wcp.module.operation.batch.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.operation.batch.dto.request.BatchJobSearchRequest;
import com.ruda.wcp.module.operation.batch.model.BatchJob;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.mapper.BatchJobMapper
 * 프로그램 목적: 배치 작업 SQL 연결 (SQL: resources/mapper/operation/batch/BatchJobMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface BatchJobMapper {

    /**
     * 메소드명 : selectJobList
     * 하는 일  : Job 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] BatchJobService 에서 호출
     * </pre>
     */
    List<BatchJob> selectJobList(BatchJobSearchRequest condition);

    /**
     * 메소드명 : countJobList
     * 하는 일  : Job 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] BatchJobService 에서 호출
     * </pre>
     */
    long countJobList(BatchJobSearchRequest condition);

    /**
     * 메소드명 : selectJob
     * 하는 일  : Job 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param jobId SQL #{jobId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] BatchJobService 에서 호출
     * </pre>
     */
    Optional<BatchJob> selectJob(@Param("jobId") Long jobId);

    /**
     * 메소드명 : countJobByName
     * 하는 일  : Job By Name 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param jobName SQL #{jobName} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] BatchJobService 에서 호출
     * </pre>
     */
    int countJobByName(@Param("jobName") String jobName);

    /**
     * 메소드명 : insertJob
     * 하는 일  : Job 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param job SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] BatchJobService 에서 호출
     * </pre>
     */
    int insertJob(BatchJob job);

    /**
     * 메소드명 : updateJob
     * 하는 일  : Job 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param job SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] BatchJobService 에서 호출
     * </pre>
     */
    int updateJob(BatchJob job);

    /**
     * 메소드명 : deleteJob
     * 하는 일  : Job 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param jobId SQL #{jobId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] BatchJobService 에서 호출
     * </pre>
     */
    int deleteJob(@Param("jobId") Long jobId);

    /**
     * 메소드명 : requestRun
     * 하는 일  : request Run 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param jobId SQL #{jobId} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] BatchJobService, OpsCheckService 에서 호출
     * </pre>
     */
    int requestRun(@Param("jobId") Long jobId, @Param("updatedBy") String updatedBy);

    int claimRun(@Param("jobId") Long jobId, @Param("updatedBy") String updatedBy);
    int countRunning(@Param("jobId") Long jobId);
    int insertRun(java.util.Map<String, Object> run);
    int finishRun(@Param("runId") Long runId, @Param("status") String status, @Param("message") String message);
    int finishJob(@Param("jobId") Long jobId, @Param("result") String result);
    int insertLegalHoliday(@Param("date") java.time.LocalDate date, @Param("name") String name, @Param("user") String user);
    int insertRunAudit(@Param("jobId") Long jobId, @Param("jobName") String jobName, @Param("user") String user);
}
