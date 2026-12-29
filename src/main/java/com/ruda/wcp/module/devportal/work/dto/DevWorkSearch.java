package com.ruda.wcp.module.devportal.work.dto;

import java.time.LocalDate;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 개발 홈에서 사용하는 목록 조회 조건이다. */
public final class DevWorkSearch {
    private DevWorkSearch() {
    }

    @Getter
    @Setter
    public static class Tasks extends PageCondition {
        @Pattern(regexp = "(?i)TASK|PR|STD")
        private String tab;
        @Pattern(regexp = "[0-9]{4}-(0[1-9]|1[0-2])")
        private String month;
        @Pattern(regexp = "today|overdue|week|none")
        private String due;
        @Pattern(regexp = "OPEN|ALL|TODO|IN_PROGRESS|DONE")
        private String status;
        @Pattern(regexp = "TASK|DEFECT|PR_REVIEW|STD_SUPPLEMENT")
        private String type;
        @YesNo
        private String includeOverdue;

        public void setInclude_overdue(String value) {
            includeOverdue = value;
        }
    }

    @Getter
    @Setter
    public static class Builds extends PageCondition {
        @Pattern(regexp = "DEV|STG")
        private String env;
        @Pattern(regexp = "SUCCESS|FAILED|RUNNING|^$")
        private String status;
        @Size(max = 100)
        private String branch;
    }

    /** 화면의 월과 빠른 조건을 실제 날짜 범위로 해석한 SQL 검색 조건이다. */
    public record TaskFilter(Tasks page, String tab, LocalDate from, LocalDate to, LocalDate today, LocalDate weekEnd) {
    }
}
