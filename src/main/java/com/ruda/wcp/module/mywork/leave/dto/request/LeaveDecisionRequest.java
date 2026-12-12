package com.ruda.wcp.module.mywork.leave.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 휴가 신청 처리(관리자) 입력. 반려(REJECT)일 때는 comment 가 필요하다. */
public record LeaveDecisionRequest(
        @NotNull @Pattern(regexp = "APPROVE|REJECT") String decision,
        @Size(max = 500) String comment) {
}
