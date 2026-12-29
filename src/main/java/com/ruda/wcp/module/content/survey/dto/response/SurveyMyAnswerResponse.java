package com.ruda.wcp.module.content.survey.dto.response;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/* ============================================================================
 * 파일명: SurveyMyAnswerResponse.java
 * 프로그램 목적: 실명 설문에서 로그인 사용자가 제출한 응답을 본인에게 반환한다.
 * 변경이력: 2026.12.28 제출 시각·문항별 답변·수정 가능 여부 응답 추가
 * ============================================================================
 */
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public record SurveyMyAnswerResponse(Instant submittedAt, List<Answer> answers, boolean editable) {

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Answer(String qId, Object value) {
    }
}

/*
 * [코드 리뷰] 응답자 ID나 응답 행 번호를 반환하지 않는다.
 * [핵심 개념] 1) 문항 ID는 응답을 기존 문항과 연결한다. 2) value는 설문 문항별 저장 형식을 유지한다.
 */
