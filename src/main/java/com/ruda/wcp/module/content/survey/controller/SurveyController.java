package com.ruda.wcp.module.content.survey.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.content.survey.dto.request.SurveyAnswerRequest;
import com.ruda.wcp.module.content.survey.dto.response.SurveyDetailResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveyListResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveyResultResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveySummaryResponse;
import com.ruda.wcp.module.content.survey.service.SurveyService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/** 사용자용 설문조사 API (/api/portal/surveys) - 목록·참여 화면·임시저장·제출·결과 통계. 로그인한 사용자 본인 기준이다. */
@Tag(name = "설문조사(사용자)")
@Slf4j
@RestController
@RequestMapping("/api/portal/surveys")
@RequiredArgsConstructor
public class SurveyController {
    private final SurveyService service;

    @Operation(summary = "설문 목록(탭 OPEN 진행 중 / DONE 참여 완료 / CLOSED 종료됨)")
    @GetMapping
    public CommonResponse<SurveyListResponse> list(
            @RequestParam(defaultValue = "OPEN") @Pattern(regexp = "OPEN|DONE|CLOSED") String tab,
            @RequestParam(required = false) @Size(max = 100) String keyword,
            @RequestParam(required = false) @Pattern(regexp = "ALL|DEPT") String target,
            @RequestParam(required = false) @Pattern(regexp = "Y|N") String anonymous,
            @RequestParam(defaultValue = "DEADLINE") @Pattern(regexp = "DEADLINE|LATEST") String sort) {
        log.info("[Controller] SurveyController.list request");
        return CommonResponse.ok(service.list(tab, keyword, target, anonymous, sort));
    }

    @Operation(summary = "설문 참여 화면(문항·내 응답)")
    @GetMapping("/{surveyId}")
    public CommonResponse<SurveyDetailResponse> detail(@PathVariable @Positive Long surveyId) {
        log.info("[Controller] SurveyController.detail request");
        return CommonResponse.ok(service.detail(surveyId));
    }

    @Operation(summary = "설문 임시저장")
    @PutMapping("/{surveyId}/draft")
    public CommonResponse<SurveySummaryResponse> saveDraft(@PathVariable @Positive Long surveyId, @Valid @RequestBody SurveyAnswerRequest request) {
        log.info("[Controller] SurveyController.saveDraft request");
        return CommonResponse.ok(service.saveDraft(surveyId, request));
    }

    @Operation(summary = "설문 최종 제출(제출 후 수정·취소 불가)")
    @PostMapping("/{surveyId}/submit")
    public CommonResponse<SurveySummaryResponse> submit(@PathVariable @Positive Long surveyId, @Valid @RequestBody SurveyAnswerRequest request) {
        log.info("[Controller] SurveyController.submit request");
        return CommonResponse.ok(service.submit(surveyId, request));
    }

    @Operation(summary = "설문 결과 통계(종료 + 결과 공개 설문만, 응답자 식별 정보 없음)")
    @GetMapping("/{surveyId}/result")
    public CommonResponse<SurveyResultResponse> result(@PathVariable @Positive Long surveyId) {
        log.info("[Controller] SurveyController.result request");
        return CommonResponse.ok(service.result(surveyId));
    }
}
