package com.ruda.wcp.module.master.calendar.dto.request;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record HolidayBatchRequest(@NotNull @Positive Long sysId,
        @NotNull @Size(max = 500) List<@NotNull @Valid Create> creates,
        @NotNull @Size(max = 500) List<@NotNull @Valid Update> updates,
        @NotNull @Size(max = 500) List<@NotNull @Valid Delete> deletes,
        @NotBlank @Size(min = 5, max = 200) String reason) {

    private static final String TYPE = "LEGAL|SUBST|TEMP|COMPANY|WORKDAY";

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Create(@NotNull LocalDate holidayDate, @NotBlank @Size(max = 100) String holidayNm,
            @NotBlank @Pattern(regexp = TYPE) String holidayTypeCode, @NotBlank @YesNo String workYn,
            @Size(max = 500) String remark) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Update(@NotNull @Positive Long holidayId, @NotNull LocalDateTime version,
            @NotBlank @Size(max = 100) String holidayNm, @NotBlank @Pattern(regexp = TYPE) String holidayTypeCode,
            @NotBlank @YesNo String workYn, @Size(max = 500) String remark) {}

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Delete(@NotNull @Positive Long holidayId, @NotNull LocalDateTime version) {}
}
