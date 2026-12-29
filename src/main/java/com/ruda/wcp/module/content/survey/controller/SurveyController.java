package com.ruda.wcp.module.content.survey.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.content.survey.dto.request.SurveyAnswerRequest;
import com.ruda.wcp.module.content.survey.dto.response.SurveyDetailResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveyListResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveyMyAnswerResponse;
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

/**
 * 사용자용 설문조사 API. 대상 설문의 목록·상세·결과와 로그인 사용자의 응답을 제공한다.
 * 변경이력: 2026.12.28 실명 설문의 본인 제출 응답 조회와 임시 응답 삭제 추가
 */
@Tag(name = "설문조사(사용자)")
@Slf4j
@RestController // 설문 API 응답을 JSON으로 반환한다.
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

    /** 실명 설문의 본인 임시 응답을 지운다. 대상 선정과 상태 판정은 서비스에서 처리한다. */
    @Operation(summary = "실명 설문의 본인 임시 응답 삭제")
    @DeleteMapping("/{surveyId}/draft")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDraft(@PathVariable @Positive Long surveyId) {
        service.deleteDraft(surveyId);
    }

    @Operation(summary = "설문 최종 제출(제출 후 수정·취소 불가)")
    @PostMapping("/{surveyId}/submit")
    public CommonResponse<SurveySummaryResponse> submit(@PathVariable @Positive Long surveyId, @Valid @RequestBody SurveyAnswerRequest request) {
        log.info("[Controller] SurveyController.submit request");
        return CommonResponse.ok(service.submit(surveyId, request));
    }

    /** 제출 응답에는 주관식 답변이 포함될 수 있어 중간 캐시에 보관하지 않는다. */
    @Operation(summary = "실명 설문의 본인 제출 응답 조회")
    @GetMapping("/{surveyId}/responses/me")
    public ResponseEntity<CommonResponse<SurveyMyAnswerResponse>> myAnswer(@PathVariable @Positive Long surveyId) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(CommonResponse.ok(service.myAnswer(surveyId)));
    }

    @Operation(summary = "설문 결과 통계(종료 + 결과 공개 설문만, 응답자 식별 정보 없음)")
    @GetMapping({"/{surveyId}/result", "/{surveyId}/results"})
    public CommonResponse<SurveyResultResponse> result(@PathVariable @Positive Long surveyId) {
        log.info("[Controller] SurveyController.result request");
        return CommonResponse.ok(service.result(surveyId));
    }
}

/*
 * [코드 리뷰] 서비스에서 설문 대상과 응답 소유자를 확인한 뒤 서버의 공통 응답을 반환한다.
 * [핵심 개념] 1) /responses/me는 로그인 주체를 사용한다. 2) no-store로 응답 저장을 막는다.
 */
