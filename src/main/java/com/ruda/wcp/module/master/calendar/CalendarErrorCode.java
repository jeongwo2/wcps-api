package com.ruda.wcp.module.master.calendar;

import org.springframework.http.HttpStatus;

import com.ruda.wcp.global.exception.ErrorCode;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.CalendarErrorCode
 * 프로그램 목적: 공휴일 업무 오류 코드
 *  - 업무 설명: 접두어 CAL. 공통 오류는 CommonErrorCode 사용.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum CalendarErrorCode implements ErrorCode {

    CALENDAR_NOT_FOUND(HttpStatus.NOT_FOUND, "CAL_001", "일정을 찾을 수 없습니다."),
    CALENDAR_INVALID_PERIOD(HttpStatus.BAD_REQUEST, "CAL_002", "종료일은 시작일보다 빠를 수 없습니다.");

    private final HttpStatus status;
    private final String code;
    private final String message;
}
