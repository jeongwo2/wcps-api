package com.ruda.wcp.module.master.calendar.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.ruda.wcp.module.master.calendar.model.BusinessCalendar;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.dto.response.CalendarResponse
 * 프로그램 목적: 공휴일 일정 1건 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record CalendarResponse(
        Long calId,
        String calTypeCode,
        String calNm,
        LocalDate startDate,
        LocalDate endDate,
        String repeatYn,
        String remark,
        LocalDateTime updatedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(CalendarResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param calendar 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static CalendarResponse from(BusinessCalendar calendar) {
        return new CalendarResponse(calendar.getCalId(), calendar.getCalTypeCode(), calendar.getCalNm(), calendar.getStartDate(),
                calendar.getEndDate(), calendar.getRepeatYn(), calendar.getRemark(), calendar.getUpdatedAt());
    }
}
