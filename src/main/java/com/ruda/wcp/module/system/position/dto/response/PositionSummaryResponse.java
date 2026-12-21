package com.ruda.wcp.module.system.position.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

/** 조회 조건과 무관한 유형별 전체 건수. */
public record PositionSummaryResponse(long rank, long duty, long job, @JsonProperty("job_grp") long jobGrp) {
}
