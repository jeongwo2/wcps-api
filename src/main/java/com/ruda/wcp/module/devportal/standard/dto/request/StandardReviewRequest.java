package com.ruda.wcp.module.devportal.standard.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 표준 신청 검토(업무 담당자) 입력. 보완 요청·반려(SUPPLEMENT·REJECT)는 의견이 필요하다. description 을 보내면 업무 정의를 그 값으로 바꾼다(승인 시 표준에 등록되는 정의). */
public record StandardReviewRequest(
        @NotNull @Pattern(regexp = "APPROVE|SUPPLEMENT|REJECT") String decision,
        @Size(max = 500) String comment,
        @Size(max = 500) String description) {
}
