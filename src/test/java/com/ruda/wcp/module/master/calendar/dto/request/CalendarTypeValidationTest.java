package com.ruda.wcp.module.master.calendar.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import jakarta.validation.Validation;

class CalendarTypeValidationTest {

    @Test
    @DisplayName("새 휴일 구분을 허용하고 기존 업무 달력 구분도 유지한다")
    void acceptsHolidayAndExistingCalendarTypes() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            for (String code : new String[] { "LEGAL_HOLIDAY", "TEMPORARY_HOLIDAY", "HOLIDAY", "FISCAL", "DEADLINE" }) {
                CalendarSaveRequest saveRequest = new CalendarSaveRequest();
                saveRequest.setCalTypeCode(code);
                assertThat(validator.validateProperty(saveRequest, "calTypeCode")).as("save code: %s", code).isEmpty();

                CalendarSearchRequest searchRequest = new CalendarSearchRequest();
                searchRequest.setCalTypeCode(code);
                assertThat(validator.validateProperty(searchRequest, "calTypeCode")).as("search code: %s", code).isEmpty();
            }

            CalendarSaveRequest invalidRequest = new CalendarSaveRequest();
            invalidRequest.setCalTypeCode("OTHER");
            assertThat(validator.validateProperty(invalidRequest, "calTypeCode")).hasSize(1);
        }
    }

    @Test
    @DisplayName("공휴일 검색 연도는 1900년부터 2100년까지만 허용한다")
    void validatesYearRange() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            CalendarSearchRequest validRequest = new CalendarSearchRequest();
            validRequest.setYear(2023);
            assertThat(validator.validateProperty(validRequest, "year")).isEmpty();

            CalendarSearchRequest invalidRequest = new CalendarSearchRequest();
            invalidRequest.setYear(1800);
            assertThat(validator.validateProperty(invalidRequest, "year")).hasSize(1);
        }
    }
}
