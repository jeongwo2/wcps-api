package com.ruda.wcp.module.content.survey.dto.response;

import java.util.List;

/** 설문 목록 응답: 탭별 건수(진행 중·참여 완료·종료됨)와 선택한 탭의 설문 카드 목록. */
public record SurveyListResponse(int openCount, int doneCount, int closedCount, List<SurveySummaryResponse> items) {
}
