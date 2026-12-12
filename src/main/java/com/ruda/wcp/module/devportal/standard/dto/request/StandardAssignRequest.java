package com.ruda.wcp.module.devportal.standard.dto.request;

import jakarta.validation.constraints.Positive;

/** 표준 신청 업무 담당자 지정 입력. assigneeId 가 null 이면 지정을 해제한다(데이터 표준 담당자 누구나 검토). */
public record StandardAssignRequest(@Positive Long assigneeId) {
}
