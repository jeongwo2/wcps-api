package com.ruda.wcp.module.system.organization.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/** 부서 사용중지 사전점검 결과. 보직과 겸직은 같은 차단 조건으로 집계한다. */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record DepartmentDeactivationResponse(int childCnt, int mainCnt, int assignmentCnt, String deactivatableYn) {}
