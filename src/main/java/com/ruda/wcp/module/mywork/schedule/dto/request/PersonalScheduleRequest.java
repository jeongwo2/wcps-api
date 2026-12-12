package com.ruda.wcp.module.mywork.schedule.dto.request;

import java.time.LocalDate;
import com.ruda.wcp.module.mywork.schedule.model.PersonalSchedule;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/* 파일명: PersonalScheduleRequest.java
 * 목적: 개인 일정 입력 검증. 순서: 요청 검증 → 모델 변환.
 * 변경이력: 2026.11.18 신규 작성.
 */
public record PersonalScheduleRequest(
        @NotNull @Pattern(regexp = "EVENT|TODO") String kind,
        @NotBlank @Size(max = 100) String title,
        @NotNull LocalDate date,
        @Pattern(regexp = "^$|^([01][0-9]|2[0-3]):[0-5][0-9]$") String time,
        @Size(max = 500) String memo) {
    /** DB가 지원하는 날짜 연도 범위를 확인한다. */
    @AssertTrue
    public boolean isDateSupported() {
        return date == null || (date.getYear() >= 1 && date.getYear() <= 9999);
    }

    /** 요청의 사용자 입력만 모델로 옮긴다. */
    public PersonalSchedule toModel() {
        PersonalSchedule item = new PersonalSchedule();
        item.setKind(kind);
        item.setTitle(title.trim());
        item.setDate(date);
        item.setTime(time == null || time.isBlank() ? null : time);
        item.setMemo(memo == null ? null : memo.trim());
        return item;
    }
}

/* [코드 리뷰] 소유자와 감사 정보는 요청에서 받지 않는다.
 * [초보자 핵심 개념] Bean Validation은 서버 입력을 검증한다. record는 불변 요청 데이터다.
 */
