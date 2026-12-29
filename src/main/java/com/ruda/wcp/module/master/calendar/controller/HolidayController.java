package com.ruda.wcp.module.master.calendar.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import jakarta.validation.constraints.NotNull;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.master.calendar.dto.request.HolidaySearchRequest;
import com.ruda.wcp.module.master.calendar.dto.response.HolidayResponses;
import com.ruda.wcp.module.master.calendar.service.HolidayService;
import com.ruda.wcp.module.master.calendar.service.HolidayBatchService;
import com.ruda.wcp.module.master.calendar.dto.request.HolidayBatchRequest;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/** 공휴일 연간 달력과 기간별 영업일 계산 API. */
@RestController
@RequestMapping("/api/com")
@RequiredArgsConstructor
public class HolidayController {

    private final HolidayService holidayService;
    private final HolidayBatchService holidayBatchService;

    @PostMapping("/holidays/batch")
    public CommonResponse<HolidayBatchService.BatchResult> saveHolidays(@Valid @RequestBody HolidayBatchRequest request) {
        return CommonResponse.ok(holidayBatchService.save(request));
    }

    @GetMapping("/holidays/histories")
    public CommonResponse<PageResponse<CamelHashMap>> histories(@RequestParam("sys_id") @Positive Long sysId,
            @Valid @ModelAttribute PageCondition page) {
        return CommonResponse.ok(holidayBatchService.histories(sysId, page));
    }

    @GetMapping("/holidays")
    public CommonResponse<PageResponse<HolidayResponses.Holiday>> holidays(@Valid @ModelAttribute HolidaySearchRequest search) {
        return CommonResponse.ok(holidayService.getHolidays(search));
    }

    @GetMapping("/holidays/excel")
    public ResponseEntity<byte[]> export(@Valid @ModelAttribute HolidaySearchRequest search) {
        var file = holidayService.export(search);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    @GetMapping("/biz-close-days")
    public CommonResponse<List<HolidayResponses.Day>> closeDays(@RequestParam("sys_id") @Positive Long sysId,
            @RequestParam @Min(1900) @Max(2100) int year) {
        return CommonResponse.ok(holidayService.getCloseDays(sysId, year));
    }

    @PostMapping("/biz-close-days/generate")
    public CommonResponse<List<HolidayService.CloseDate>> previewCloseDays(@Valid @RequestBody ClosePreview request) {
        return CommonResponse.ok(holidayService.previewCloseDays(request.sysId(), request.year(),
                request.ruleCode(), request.ruleVal()));
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ClosePreview(@NotNull @Positive Long sysId, @NotNull @Min(1900) @Max(2100) Integer year,
            @NotNull HolidayService.CloseRule ruleCode, @NotNull @Min(0) @Max(31) Integer ruleVal) {}

    @GetMapping("/holidays/calendar")
    public CommonResponse<HolidayResponses.CalendarView> calendar(@RequestParam("sys_id") @Positive Long sysId,
            @RequestParam @Min(1900) @Max(2100) int year) {
        return CommonResponse.ok(holidayService.getCalendar(sysId, year));
    }

    @GetMapping("/holidays/check-date")
    public CommonResponse<HolidayResponses.DateCheck> checkDate(@RequestParam("sys_id") @Positive Long sysId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return CommonResponse.ok(holidayService.checkDate(sysId, date));
    }

    @GetMapping("/business-days/calc")
    public CommonResponse<HolidayResponses.Calculation> calculate(@RequestParam("sys_id") @Positive Long sysId,
            @RequestParam Mode mode,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(name = "base_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baseDate,
            @RequestParam(required = false) Integer n) {
        return CommonResponse.ok(switch (mode) {
            case COUNT -> holidayService.count(sysId, from, to);
            case ADD -> holidayService.add(sysId, baseDate, n);
        });
    }

    public enum Mode { COUNT, ADD }
}
