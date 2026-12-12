package com.ruda.wcp.module.operation.batch.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.dto.request.BatchJobSearchRequest
 * 프로그램 목적: 배치 작업 검색 조건. 정렬은 작업명 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class BatchJobSearchRequest extends PageCondition {

    @Size(max = 50)
    private String jobName; // 작업명 부분 일치

    @YesNo
    private String useYn;
}
