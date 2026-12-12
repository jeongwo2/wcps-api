package com.ruda.wcp.module.mywork.leave.dto.request;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 휴가 신청 입력. 신청자·차감 일수·상태는 받지 않는다(서버가 로그인 사용자와 근무일로 계산).
 * 반차(HALF_AM·HALF_PM)는 시작일과 종료일이 같아야 한다.
 */
public record LeaveCreateRequest(
        @NotNull @Pattern(regexp = "ANNUAL|HALF_AM|HALF_PM") String type,
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @Size(max = 500) String reason) {
}
