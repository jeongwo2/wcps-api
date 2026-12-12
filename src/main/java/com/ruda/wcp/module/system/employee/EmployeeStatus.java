package com.ruda.wcp.module.system.employee;

import java.util.Arrays;

/** 사원 재직 상태와 화면 표시명을 한곳에서 관리한다. */
public enum EmployeeStatus {
    ACTIVE("재직"),
    ON_LEAVE("휴직"),
    RETIRED("퇴사");

    private final String label;

    EmployeeStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static boolean contains(String code) {
        return Arrays.stream(values()).anyMatch(status -> status.name().equals(code));
    }

    public static String labelOf(String code) {
        return Arrays.stream(values())
                .filter(status -> status.name().equals(code))
                .map(EmployeeStatus::getLabel)
                .findFirst()
                .orElse(code);
    }
}
