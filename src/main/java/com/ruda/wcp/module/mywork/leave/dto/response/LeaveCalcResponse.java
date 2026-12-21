package com.ruda.wcp.module.mywork.leave.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.leave.dto.response.LeaveCalcResponse
 * 프로그램 목적: 휴가 신청 전 일수 미리보기 응답(차감 일수, 신청 전·후 잔여, 신청 가능 여부).
 *  - 사용처    : 휴가 신청 화면(MYW_LEAVE) 기간·유형 선택 시 호출(GET /api/portal/leaves/calc)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.20  WCPS    최초작성
 * ============================================================================
 */
public record LeaveCalcResponse(String type, LocalDate startDate, LocalDate endDate, BigDecimal days,
                                BigDecimal remainingBefore, BigDecimal remainingAfter, boolean allowed, boolean overlapped) {
}
