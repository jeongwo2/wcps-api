package com.ruda.wcp.module.master.calendar.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.master.calendar.model.BusinessCalendar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruda.wcp.module.master.calendar.CalendarPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.dto.request.CalendarSaveRequest
 * 프로그램 목적: 공휴일 일정 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class CalendarSaveRequest {

    @NotBlank
    @Pattern(regexp = CalendarPatterns.TYPE)
    private String calTypeCode;

    @NotBlank
    @Size(max = 100)
    private String calNm;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @NotBlank
    @YesNo
    private String repeatYn;

    @Size(max = 500)
    private String remark;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param calId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public BusinessCalendar toModel(Long calId) {
        BusinessCalendar calendar = new BusinessCalendar();
        calendar.setCalId(calId);
        calendar.setCalTypeCode(calTypeCode);
        calendar.setCalNm(calNm);
        calendar.setStartDate(startDate);
        calendar.setEndDate(endDate);
        calendar.setRepeatYn(repeatYn);
        calendar.setRemark(remark);
        return calendar;
    }
}
