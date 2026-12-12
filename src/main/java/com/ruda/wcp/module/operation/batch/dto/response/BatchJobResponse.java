package com.ruda.wcp.module.operation.batch.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.module.operation.batch.model.BatchJob;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.dto.response.BatchJobResponse
 * 프로그램 목적: 배치 작업 1건 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record BatchJobResponse(
        Long jobId,
        String jobName,
        String cronExpr,
        String jobDesc,
        String useYn,
        LocalDateTime lastRunAt,
        String lastResultCode,
        LocalDateTime runRequestedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(BatchJobResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param job 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static BatchJobResponse from(BatchJob job) {
        return new BatchJobResponse(job.getJobId(), job.getJobName(), job.getCronExpr(), job.getJobDesc(), job.getUseYn(),
                job.getLastRunAt(), job.getLastResultCode(), job.getRunRequestedAt());
    }
}
