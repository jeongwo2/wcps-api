package com.ruda.wcp.module.mywork.leave.dto.response;

import java.math.BigDecimal;

/** 연차 잔여 현황. remaining = total - used - pending(승인 대기 중인 신청 일수). */
public record LeaveBalanceResponse(int year, BigDecimal total, BigDecimal used, BigDecimal pending, BigDecimal remaining) {
}
