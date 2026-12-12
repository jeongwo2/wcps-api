package com.ruda.wcp.module.content.survey.dto.request;

import java.util.Map;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 설문 임시저장·제출 입력. 키는 문항 번호(문자열), 값은 단일 선택·주관식=문자열, 복수 선택=문자열 배열. 문항별 검증은 서비스에서 한다. */
public record SurveyAnswerRequest(@NotNull @Size(max = 50) Map<@Size(max = 10) String, Object> answers) {
}
