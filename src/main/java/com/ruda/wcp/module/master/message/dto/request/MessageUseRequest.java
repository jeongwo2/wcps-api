package com.ruda.wcp.module.master.message.dto.request;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record MessageUseRequest(@Valid @NotNull @Size(min = 1, max = 100) List<@NotNull Item> items,
        @NotBlank @YesNo String useYn, @NotBlank @Size(min = 5, max = 200) String changeReason) {

    public record Item(@NotNull @Positive Long id, @NotNull LocalDateTime version) {}
}
