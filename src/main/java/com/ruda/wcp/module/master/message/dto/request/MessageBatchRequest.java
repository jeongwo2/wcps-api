package com.ruda.wcp.module.master.message.dto.request;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.module.master.message.MessagePatterns;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record MessageBatchRequest(@NotNull @Positive Long sysId,
        @NotBlank @Pattern(regexp = MessagePatterns.CODE) String messageCode,
        @NotBlank @Pattern(regexp = MessagePatterns.LEVEL) String messageType,
        @Valid @NotNull @Size(min = 1, max = 5) List<@NotNull Item> items,
        @NotBlank @Size(min = 5, max = 200) String changeReason) {

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Item(@Positive Long messageId, @NotBlank @Pattern(regexp = "ko|en|ja|zh|vi") String locale,
            @NotBlank @Size(max = 200) String messageText, LocalDateTime version) {}
}
