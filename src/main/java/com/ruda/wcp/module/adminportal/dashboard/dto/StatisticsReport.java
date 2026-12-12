package com.ruda.wcp.module.adminportal.dashboard.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import com.ruda.wcp.global.util.DateTimeUtils;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

/** OAM_STAT_USE: 동일 길이의 직전 기간과 비교한다. 현재 조직 기준이며 개인 정보는 반환하지 않는다. */
public record StatisticsReport(LocalDate from, LocalDate to, LocalDate previousFrom, LocalDate previousTo,
        Long departmentId, boolean workdaysOnly, LocalDateTime generatedAt, List<Day> days,
        List<Day> previousDays, List<Department> departments) {
    @Getter @Setter
    public static class Search {
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate from = DateTimeUtils.today().minusDays(29);
        @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate to = DateTimeUtils.today();
        @Positive private Long departmentId;
        private boolean workdaysOnly = true;
    }
    /** 결재 완료는 기간 내 생성된 비임시 문서 중 현재 APPROVED 상태인 건수다. */
    public record Day(LocalDate date, boolean workday, long visitors, long logins, long loginFailures,
            long posts, long submitted, long approved, long attendance, long notifications, long delivered) {}
    /** 부서 직속 재직자와 기간 중 성공 로그인 재직자(중복 제거). 계정 미발급 재직자도 분모에 포함한다. */
    public record Department(long id, String name, long employees, long active) {}
}
