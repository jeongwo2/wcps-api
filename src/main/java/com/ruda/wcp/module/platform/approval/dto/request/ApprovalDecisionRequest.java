package com.ruda.wcp.module.platform.approval.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** 현재 결재자의 승인·반려 요청. */
public record ApprovalDecisionRequest(
        @NotBlank @Pattern(regexp = "APPROVE|REJECT") String decision,
        @Size(max = 500) String comment,
        @NotNull @PositiveOrZero Long version) {
}
