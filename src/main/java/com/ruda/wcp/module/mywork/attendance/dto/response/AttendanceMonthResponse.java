package com.ruda.wcp.module.mywork.attendance.dto.response;

import java.util.List;

/** 월별 내 근태 현황: 일별 기록과 요약(출근일수·지각·조퇴). */
public record AttendanceMonthResponse(String month, List<AttendanceResponse> records,
        int workDays, int lateCount, int earlyLeaveCount) {
}
