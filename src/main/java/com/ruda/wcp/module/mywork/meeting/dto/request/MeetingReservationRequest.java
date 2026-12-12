package com.ruda.wcp.module.mywork.meeting.dto.request;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** 회의실 예약 등록·수정 전용 입력 DTO. */
public record MeetingReservationRequest(
        @NotNull @Positive Long roomId,
        @NotNull LocalDate date,
        @NotBlank @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]") String start,
        @NotBlank @Pattern(regexp = "(?:[01][0-9]|2[0-3]):[0-5][0-9]") String end,
        @NotBlank @Size(max = 100) String title,
        @Size(max = 19) List<@NotNull @Positive Long> attendeeIds,
        @Size(max = 1000) String memo,
        Boolean syncCalendar) {
}
