package com.ruda.wcp.module.mywork.workitem.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 일괄승인 본문. 대상 1~50건. */
public record WorkItemBatchRequest(
        @NotEmpty @Size(max = 50) List<@Positive Long> workItemIds,
        @Size(max = 500) String batchComment) {
}
