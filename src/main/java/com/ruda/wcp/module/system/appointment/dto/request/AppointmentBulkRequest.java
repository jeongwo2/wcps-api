package com.ruda.wcp.module.system.appointment.dto.request;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.dto.request.AppointmentBulkRequest
 * 프로그램 목적: 선택 발령 일괄 취소·즉시적용 요청 (1~100건, 사유 필수)
 * 변경이력: 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
public class AppointmentBulkRequest {

    public static final int MAX_IDS = 100;

    @NotEmpty
    @Size(max = MAX_IDS)
    private List<@Positive Long> apptIds;

    @NotBlank
    @Size(max = 200)
    private String reason;
}
