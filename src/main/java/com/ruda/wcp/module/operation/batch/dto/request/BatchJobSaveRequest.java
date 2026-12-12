package com.ruda.wcp.module.operation.batch.dto.request;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.operation.batch.model.BatchJob;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.dto.request.BatchJobSaveRequest
 * 프로그램 목적: 배치 작업 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 *  - 업무 설명: 최근 실행 결과·시각은 실행기가 기록하므로 요청으로 받지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class BatchJobSaveRequest {

    @UpperSnakeCode // 등록 시 필수, 수정에서는 URL 경로의 PK 로 대상을 정하므로 값을 무시한다
    @Size(max = 50)
    private String jobName;

    @NotBlank
    @Size(max = 50)
    @Pattern(regexp = "^[0-9*/,\\-?LW#A-Za-z]+( [0-9*/,\\-?LW#A-Za-z]+){4}$") // 공백으로 구분된 5칸 (허용 문자만)
    private String cronExpr;

    @Size(max = 200)
    private String jobDesc;

    @NotBlank
    @YesNo
    private String useYn;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param jobId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public BatchJob toModel(Long jobId) {
        BatchJob job = new BatchJob();
        job.setJobId(jobId);
        job.setJobName(jobName);
        job.setCronExpr(cronExpr);
        job.setJobDesc(jobDesc);
        job.setUseYn(useYn);
        return job;
    }
}
