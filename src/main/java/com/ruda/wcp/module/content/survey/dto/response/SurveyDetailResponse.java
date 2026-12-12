package com.ruda.wcp.module.content.survey.dto.response;

import java.util.List;
import java.util.Map;

/** 설문 참여 화면 응답: 요약 + 안내 문구 + 문항 정의 + 내 응답(임시저장·제출분). 문항은 meta_json 의 questions 구조를 그대로 내려준다. */
public record SurveyDetailResponse(SurveySummaryResponse summary, String description, List<Map<String, Object>> questions,
        Map<String, Object> myAnswers) {
}
