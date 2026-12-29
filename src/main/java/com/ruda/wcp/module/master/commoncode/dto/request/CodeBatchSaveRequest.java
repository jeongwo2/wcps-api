package com.ruda.wcp.module.master.commoncode.dto.request;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 한 그룹에서 함께 저장할 신규 및 수정 코드. */
public record CodeBatchSaveRequest(@NotEmpty @Size(max = 100) List<@NotNull @Valid Item> items) {

    public record Item(@Positive Long codeId, LocalDateTime version, @NotNull @Valid CodeSaveRequest value) {}
}
