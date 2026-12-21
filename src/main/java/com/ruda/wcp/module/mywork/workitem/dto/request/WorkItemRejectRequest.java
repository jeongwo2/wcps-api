package com.ruda.wcp.module.mywork.workitem.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** 단건 반려 본문. 사유는 공백 제외 1~500자 필수. */
public record WorkItemRejectRequest(@NotBlank @Size(max = 500) String reason, @PositiveOrZero Long version) {
}
