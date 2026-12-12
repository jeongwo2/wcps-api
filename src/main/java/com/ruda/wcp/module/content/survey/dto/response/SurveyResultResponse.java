package com.ruda.wcp.module.content.survey.dto.response;

import java.util.List;

/**
 * 설문 결과 통계. 응답자 신원은 어떤 설문에서도 내려주지 않고(익명·실명 모두 집계만), 선택 비율(%)·건수와 주관식 의견 본문만 포함한다.
 * 비율은 해당 문항에 응답한 인원 기준이다(복수 선택은 합이 100% 를 넘을 수 있다).
 */
public record SurveyResultResponse(SurveySummaryResponse summary, long respondents, List<QuestionResult> questions) {

    /** 문항별 결과. SINGLE·MULTI 는 items, TEXT 는 texts(최대 100건, 최신순)를 채운다. */
    public record QuestionResult(int qNo, String type, String title, long answered, List<Item> items, List<String> texts) {
    }

    /** 보기별 건수·비율(소수 첫째 자리)·최다 선택 여부. */
    public record Item(String label, long count, double percent, boolean top) {
    }
}
