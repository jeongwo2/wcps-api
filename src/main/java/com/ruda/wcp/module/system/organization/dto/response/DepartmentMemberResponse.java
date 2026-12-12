package com.ruda.wcp.module.system.organization.dto.response;

import java.time.LocalDate;
import com.ruda.wcp.global.util.CamelHashMap;

/** 계정 미발급 직원도 표시한다. 관리자 화면에 필요한 소속·직급·재직 상태만 제공한다. */
public record DepartmentMemberResponse(Long userId, String affiliation, String employeeNo, String name,
        String position, String duty, String employeeStatus, String accountStatus, boolean head,
        LocalDate startDate, LocalDate endDate) {
    public static DepartmentMemberResponse from(CamelHashMap r) {
        return new DepartmentMemberResponse(r.getLong("userId"), r.getString("affiliation"), r.getString("employeeNo"),
                r.getString("memberName"), r.getString("positionName", r.getString("positionCode")), r.getString("dutyName", r.getString("dutyCode")), r.getString("employeeStatus"),
                r.getString("accountStatus"), r.getInt("headCount", 0) > 0, r.getLocalDate("startDate"), r.getLocalDate("endDate"));
    }
}
