package com.ruda.wcp.module.master.calendar.dto.request;

import com.ruda.wcp.global.api.PageCondition;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 시스템·연도별 휴일 목록 조건. */
@Getter
@Setter
public class HolidaySearchRequest extends PageCondition {

    @Positive
    private Long sysId;

    @Min(1900)
    @Max(2100)
    private Integer year;

    @Pattern(regexp = "LEGAL|SUBST|TEMP|COMPANY|WORKDAY")
    private String holidayTypeCode;

    @Size(max = 100)
    private String holidayName;

    public void setSys_id(Long id) { this.sysId = id; }
    public void setHoliday_type_code(String type) { this.holidayTypeCode = type; }
    public void setHoliday_nm(String name) { this.holidayName = name; }
}
