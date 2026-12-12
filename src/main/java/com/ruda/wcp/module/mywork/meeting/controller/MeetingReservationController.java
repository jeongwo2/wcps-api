package com.ruda.wcp.module.mywork.meeting.controller;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.mywork.meeting.dto.request.MeetingReservationRequest;
import com.ruda.wcp.module.mywork.meeting.dto.response.MeetingAttendeeResponse;
import com.ruda.wcp.module.mywork.meeting.dto.response.MeetingReservationResponse;
import com.ruda.wcp.module.mywork.meeting.dto.response.MeetingRoomResponse;
import com.ruda.wcp.module.mywork.meeting.service.MeetingReservationService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** 회의실 시간표와 로그인 사용자의 예약 API. */
@Slf4j
@RestController
@RequestMapping("/api/portal")
@RequiredArgsConstructor
public class MeetingReservationController {
    private final MeetingReservationService service;

    @GetMapping("/meeting-rooms")
    public CommonResponse<List<MeetingRoomResponse>> rooms(
            @RequestParam @Valid LocalDate date, HttpServletRequest request) {
        log.info("[Controller] MeetingReservationController.rooms request");
        return CommonResponse.ok(service.rooms(date, WebRequestUtils.getClientIp(request)));
    }

    @GetMapping("/meeting-reservations")
    public CommonResponse<List<MeetingReservationResponse>> mine(
            @RequestParam(defaultValue = "UPCOMING")
            @Pattern(regexp = "UPCOMING|PAST|ALL") String view,
            HttpServletRequest request) {
        log.info("[Controller] MeetingReservationController.mine request");
        return CommonResponse.ok(service.mine(view, WebRequestUtils.getClientIp(request)));
    }

    @GetMapping("/meeting-reservations/attendees")
    public CommonResponse<List<MeetingAttendeeResponse>> attendees(
            @RequestParam @Size(min = 1, max = 50) String keyword, HttpServletRequest request) {
        log.info("[Controller] MeetingReservationController.attendees request");
        return CommonResponse.ok(service.searchAttendees(keyword, WebRequestUtils.getClientIp(request)));
    }

    @PostMapping("/meeting-reservations")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<MeetingReservationResponse> create(
            @Valid @RequestBody MeetingReservationRequest input, HttpServletRequest request) {
        log.info("[Controller] MeetingReservationController.create request");
        return CommonResponse.ok(service.create(input, WebRequestUtils.getClientIp(request)));
    }

    @PutMapping("/meeting-reservations/{reservationId}")
    public CommonResponse<MeetingReservationResponse> update(
            @PathVariable @Positive Long reservationId,
            @Valid @RequestBody MeetingReservationRequest input, HttpServletRequest request) {
        log.info("[Controller] MeetingReservationController.update request");
        return CommonResponse.ok(service.update(reservationId, input, WebRequestUtils.getClientIp(request)));
    }

    @DeleteMapping("/meeting-reservations/{reservationId}")
    public CommonResponse<Void> cancel(
            @PathVariable @Positive Long reservationId, HttpServletRequest request) {
        log.info("[Controller] MeetingReservationController.cancel request");
        service.cancel(reservationId, WebRequestUtils.getClientIp(request));
        return CommonResponse.ok();
    }
}
