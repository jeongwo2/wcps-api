package com.ruda.wcp.module.mywork.schedule.dto.response;

import java.time.LocalDate;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.mywork.schedule.model.PersonalSchedule;

/* 파일명: PersonalScheduleResponse.java
 * 목적: 일정 화면 응답. 순서: 모델 → 응답 변환.
 * 변경이력: 2026.11.18 신규 작성.
 */
public record PersonalScheduleResponse(Long id, String kind, String title, LocalDate date,
                                       String time, String memo, boolean done) {
    /** 모델을 화면 응답으로 변환한다. */
    public static PersonalScheduleResponse from(PersonalSchedule item) {
        return new PersonalScheduleResponse(item.getId(), item.getKind(), item.getTitle(), item.getDate(),
                item.getTime() == null ? "" : item.getTime(), item.getMemo() == null ? "" : item.getMemo(),
                YesNo.Y.equals(item.getDoneYn()));
    }
}

/* [코드 리뷰] 소유자와 감사 정보를 응답에서 제외한다.
 * [초보자 핵심 개념] record는 응답 구조를 정의한다. boolean은 화면의 완료 상태다.
 */
