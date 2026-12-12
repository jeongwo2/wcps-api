package com.ruda.wcp.module.system.position.dto.request;

import java.time.LocalDate;
import com.ruda.wcp.global.request.PageCondition;
import lombok.Getter;
import lombok.Setter;

/** 인사 기준 변경이력 조회 기간과 공통 페이징 조건. */
@Getter
@Setter
public class PositionHistorySearchRequest extends PageCondition {
    private LocalDate fromDate;
    private LocalDate toDate;

    public void setFrom_date(String value) {
        fromDate = parseDate(value);
    }
    public void setTo_date(String value) {
        toDate = parseDate(value);
    }

    private static LocalDate parseDate(String value) {
        return value == null || value.isBlank() ? null : LocalDate.parse(value);
    }

    /**
     * 메소드명 : getToExclusive
     * 하는 일  : ToExclusive 값을 돌려준다.
     * @param toDate.plusDays(1 입력값
     * @return LocalDate
     */
    public LocalDate getToExclusive() { return toDate == null ? null : toDate.plusDays(1); }
}
