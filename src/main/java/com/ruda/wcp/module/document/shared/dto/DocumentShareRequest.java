package com.ruda.wcp.module.document.shared.dto;
import java.time.LocalDate;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
/** 외부 입력에는 소유자와 감사 필드를 받지 않는다. */
public record DocumentShareRequest(@NotNull @Positive Long userId,
        @NotNull @Pattern(regexp = "READ|EDIT") String permission, LocalDate expires) {}

