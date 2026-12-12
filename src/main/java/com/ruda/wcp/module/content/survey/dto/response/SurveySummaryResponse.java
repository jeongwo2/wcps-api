package com.ruda.wcp.module.content.survey.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 설문 카드·상세 공통 요약. 상태(READY/ING/END)는 기간으로 산출하고, dDay 는 진행 중일 때만 값이 있다(0=오늘 마감).
 * myStatus: NONE 미참여 / DRAFT 임시저장 / SUBMITTED 제출 완료. 익명 설문이어도 본인 상태만 내려주고 다른 응답자 정보는 없다.
 */
public record SurveySummaryResponse(Long id, String title, boolean anonymous, String targetType, String targetName, LocalDate startDate,
        LocalDate endDate, String status, Integer dDay, int questionCount, int minutes, String organizer, long participants,
        long targetCount, double participationRate, String myStatus, LocalDateTime mySubmittedAt, int myAnsweredCount, boolean resultOpen) {
}
