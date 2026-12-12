package com.ruda.wcp.module.devportal.work.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruda.wcp.module.devportal.work.DevWorkPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 개발 할 일·일정·빌드 입력 모음. 담당자·상태 초기값·감사 값은 받지 않는다(서버가 로그인 사용자로 정한다).
 */
public final class DevWorkRequests {

    private DevWorkRequests() {
    }

    /** 내 할 일 등록. 담당자는 항상 로그인 사용자다. 표준 신청 보완(STD_SUPPLEMENT)은 시스템이 만들므로 직접 등록할 수 없다. */
    public record TaskCreate(
            @NotNull @Pattern(regexp = "TASK|DEFECT|PR_REVIEW") String type,
            @NotBlank @Size(max = 200) String title,
            LocalDate dueDate,
            @Size(max = 300) String refNote) {
    }

    /** 내 할 일 상태 변경. */
    public record TaskStatus(@NotNull @Pattern(regexp = DevWorkPatterns.TASK_STATUS) String status) {
    }

    /** 개발 일정(마일스톤) 등록(관리자). */
    public record MilestoneCreate(
            @NotBlank @Size(max = 100) String projectName,
            @NotNull @Pattern(regexp = "DEV_DONE|INTEGRATION_TEST|REVIEW|DEPLOY") String type,
            @NotBlank @Size(max = 200) String title,
            @NotNull LocalDate date) {
    }

    /** 빌드 결과 등록(관리자). 외부 CI 연동 없이 입력값만 보관한다. */
    public record BuildCreate(
            @NotBlank @Size(max = 100) String projectName,
            @NotBlank @Size(max = 30) String buildNo,
            @NotNull @Pattern(regexp = "SUCCESS|FAILED|RUNNING") String status,
            LocalDateTime finishedAt,
            @Size(max = 300) String detail) {
    }
}
