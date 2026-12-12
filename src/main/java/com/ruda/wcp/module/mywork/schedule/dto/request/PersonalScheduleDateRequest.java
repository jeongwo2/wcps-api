package com.ruda.wcp.module.mywork.schedule.dto.request;

import java.time.LocalDate;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/* 파일명: PersonalScheduleDateRequest.java
 * 목적: 일정 이동 시 변경 가능한 날짜·시간만 검증한다.
 * 주요 기능: 날짜 범위·시간 검증. 순서: 요청 검증 → 본인 일정 이동.
 * 변경이력: 2026.11.19 드래그 이동 요청 추가.
 */
public record PersonalScheduleDateRequest(
        @NotNull LocalDate date,
        @Pattern(regexp = "^$|^([01][0-9]|2[0-3]):[0-5][0-9]$") String time) {
    /** DB가 지원하지 않는 연도를 차단한다. */
    @AssertTrue
    public boolean isDateSupported() {
        return date == null || (date.getYear() >= 1 && date.getYear() <= 9999);
    }
}

/* [코드 리뷰] 제목·완료 상태·소유자는 변경 요청에서 받지 않는다.
 * [초보자 핵심 개념] LocalDate는 시각 없는 날짜다. Bean Validation은 서버 입력을 검증한다.
 */
