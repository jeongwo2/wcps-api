package com.ruda.wcp.module.mywork.meeting;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** 회의실 예약 업무 오류 코드 (MEET_001 ~ MEET_006, GlobalExceptionHandler 가 응답으로 변환). */
@Getter
@RequiredArgsConstructor
public enum MeetingErrorCode implements ErrorCode {
    ROOM_NOT_FOUND(HttpStatus.NOT_FOUND, "MEET_001", "사용할 수 있는 회의실을 찾을 수 없습니다."),
    SLOT_CONFLICT(HttpStatus.CONFLICT, "MEET_002", "선택한 시간에 이미 예약이 있습니다. 다른 시간이나 회의실을 선택해 주세요."),
    INVALID_TIME(HttpStatus.BAD_REQUEST, "MEET_003", "예약 날짜와 30분 단위 시작·종료 시각을 운영 시간 내에서 확인해 주세요."),
    OVER_CAPACITY(HttpStatus.BAD_REQUEST, "MEET_004", "참석 인원이 회의실 수용 인원을 초과합니다."),
    ATTENDEE_INVALID(HttpStatus.BAD_REQUEST, "MEET_005", "유효한 참석자를 선택해 주세요."),
    NOT_CANCELLABLE(HttpStatus.CONFLICT, "MEET_006", "본인의 예약확정 건 중 지난 예약이 아닌 건만 변경·취소할 수 있습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
