package com.ruda.wcp.module.system.appointment.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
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

    @Size(min = 1, max = MAX_IDS)
    private List<@NotNull @Positive Long> apptIds;

    @Size(min = 1, max = MAX_IDS)
    private List<@NotNull @Valid Item> items;

    @JsonIgnore
    @AssertTrue(message = "items 또는 appt_ids 중 하나만 입력해 주세요.")
    public boolean isSelectionValid() {
        return (items == null) != (apptIds == null)
                && (items == null || items.stream().filter(java.util.Objects::nonNull).map(Item::apptId).distinct().count() == items.size());
    }

    /** 화면에서 조회한 버전으로 확인하며, 기존 ID 목록 요청도 처리한다. */
    public List<Item> selections() {
        return items == null ? apptIds.stream().distinct().map(id -> new Item(id, null)).toList() : items;
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Item(@NotNull @Positive Long apptId, @NotNull @PositiveOrZero Integer version) {}

    @NotBlank
    @Size(max = 200)
    private String reason;
}
