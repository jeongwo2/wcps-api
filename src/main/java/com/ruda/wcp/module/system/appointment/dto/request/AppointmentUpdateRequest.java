package com.ruda.wcp.module.system.appointment.dto.request;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

/* 발령 수정 요청(적용대기·수기 발령만). version 은 낙관적 잠금 값이다. (2026.12.13 WCPS 최초작성) */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
@Getter
@Setter
public class AppointmentUpdateRequest extends AppointmentBaseRequest {

    @NotNull
    @PositiveOrZero
    private Integer version;
}
