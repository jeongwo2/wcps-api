package com.ruda.wcp.module.content.survey.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.content.survey.SurveyErrorCode;
import com.ruda.wcp.module.content.survey.dto.request.SurveyAnswerRequest;
import com.ruda.wcp.module.content.survey.dto.response.SurveyDetailResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveyListResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveyMyAnswerResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveyResultResponse;
import com.ruda.wcp.module.content.survey.dto.response.SurveyResultResponse.Item;
import com.ruda.wcp.module.content.survey.dto.response.SurveyResultResponse.QuestionResult;
import com.ruda.wcp.module.content.survey.dto.response.SurveySummaryResponse;
import com.ruda.wcp.module.content.survey.mapper.SurveyMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.ruda.wcp.global.validation.YesNo;

/**
 * 파일명: SurveyService.java
 * 프로그램 목적: 일반 사용자 설문조사 - 목록(탭·필터), 참여 화면, 임시저장, 최종 제출, 결과 통계.
 * 주요 기능: 1) 대상 검증(전사 + 원소속·겸직 부서)  2) 문항별 응답 검증  3) 중복 참여 차단  4) 종료+결과 공개 설문의 익명 집계
 * 데이터: 설문 = tb_board_post(BRD_SURVEY, meta_json 에 문항·익명·결과 공개), 응답 = tb_survey_event_rsp(DRAFT/SUBMITTED).
 * 변경이력: 2026.12.28 실명 설문의 본인 제출 응답 조회와 임시 응답 삭제 추가.
 * 2026.11.23 신규 작성.
 */
@Slf4j
@Service // 설문조사 업무 서비스
@RequiredArgsConstructor
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional 로 덮어쓴다
public class SurveyService {
    public static final String TAB_OPEN = "OPEN";
    public static final String TAB_DONE = "DONE";
    public static final String TAB_CLOSED = "CLOSED";

    private static final String READY = "READY";
    private static final String ING = "ING";
    private static final String END = "END";
    private static final String DRAFT = "DRAFT";
    private static final String SUBMITTED = "SUBMITTED";
    private static final String NONE = "NONE";
    private static final String YES = YesNo.Y;
    private static final int DEFAULT_TEXT_MAX = 500;
    private static final int RESULT_TEXT_LIMIT = 100;

    private final SurveyMapper mapper;
    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)

    // ------------------------------------------------------------------------
    // [조회] 목록 · 상세 · 결과
    // ------------------------------------------------------------------------

    /**
     * 탭(OPEN 진행 중·미제출 / DONE 내가 제출 / CLOSED 종료됨)별 설문 카드 목록. 탭별 건수는 키워드 조건만 적용한 전체 기준이다.
     * @param target ALL(전사)·DEPT(부서 전용)·null  @param anonymous Y·N·null  @param sort DEADLINE(마감 임박순)·LATEST(최신순)
     */
    public SurveyListResponse list(String tab, String keyword, String target, String anonymous, String sort) {
        Long userId = userIdResolver.requireUserId();
        LocalDate today = DateTimeUtils.today();
        List<SurveySummaryResponse> all = mapper.selectSurveys(userId, deptIds(userId, today), StringUtils.trimToNull(keyword), null).stream()
                .map(row -> summary(row, today)).filter(item -> !READY.equals(item.status())).toList();
        int open = (int) all.stream().filter(item -> inTab(item, TAB_OPEN)).count();
        int done = (int) all.stream().filter(item -> inTab(item, TAB_DONE)).count();
        int closed = (int) all.stream().filter(item -> inTab(item, TAB_CLOSED)).count();
        Comparator<SurveySummaryResponse> order = "LATEST".equals(sort)
                ? Comparator.comparing(SurveySummaryResponse::startDate).reversed().thenComparing(SurveySummaryResponse::id)
                : TAB_OPEN.equals(tab) ? Comparator.comparing(SurveySummaryResponse::endDate).thenComparing(SurveySummaryResponse::id)
                        : Comparator.comparing(SurveySummaryResponse::endDate).reversed().thenComparing(SurveySummaryResponse::id);
        List<SurveySummaryResponse> items = all.stream().filter(item -> inTab(item, tab))
                .filter(item -> target == null || target.equals(item.targetType()))
                .filter(item -> anonymous == null || (YES.equals(anonymous) == item.anonymous()))
                .sorted(order).toList();
        return new SurveyListResponse(open, done, closed, items);
    }

    /** 참여 화면용 상세(문항·내 응답). 대상이 아니거나 예정 상태의 설문은 존재 여부를 숨기려고 404 로 응답한다. */
    public SurveyDetailResponse detail(Long surveyId) {
        CamelHashMap row = visibleRow(surveyId);
        SurveySummaryResponse summary = summary(row, DateTimeUtils.today());
        if (READY.equals(summary.status())) {
            throw new BusinessException(SurveyErrorCode.NOT_OPEN);
        }
        Map<String, Object> myAnswers = row.getString("myAnswers") == null ? Map.of() : JsonUtils.toMap(row.getString("myAnswers"));
        return new SurveyDetailResponse(summary, row.getString("postCntnt", ""), questions(row), myAnswers);
    }

    /**
     * [2 단계] 내가 볼 수 있는 설문에서 제출한 내 응답만 조회한다.
     * 실명으로 확인되지 않거나 제출 이력이 없으면 같은 404를 반환한다.
     * [사용처] SurveyController.myAnswer
     */
    public SurveyMyAnswerResponse myAnswer(Long surveyId) {
        CamelHashMap row = visibleRow(surveyId);
        requireNamedSurvey(row);
        if (!SUBMITTED.equals(row.getString("myStatus"))) {
            throw new BusinessException(SurveyErrorCode.NOT_FOUND);
        }
        List<SurveyMyAnswerResponse.Answer> answers = JsonUtils.toMap(row.getString("myAnswers")).entrySet().stream()
                .map(entry -> new SurveyMyAnswerResponse.Answer(entry.getKey(), entry.getValue())).toList();
        // 제출 후 수정 정책이 확정되기 전까지 현재 제출 완료 상태를 유지한다.
        return new SurveyMyAnswerResponse(row.getLocalDateTime("myAt").atZone(DateTimeUtils.ZONE_SEOUL).toInstant(), answers, false);
    }

    /** 종료 + 결과 공개 설문의 문항별 집계. 응답자 신원은 조회·응답하지 않는다(익명·실명 공통). */
    public SurveyResultResponse result(Long surveyId) {
        CamelHashMap row = visibleRow(surveyId);
        SurveySummaryResponse summary = summary(row, DateTimeUtils.today());
        if (!END.equals(summary.status()) || !summary.resultOpen()) {
            throw new BusinessException(SurveyErrorCode.RESULT_NOT_OPEN);
        }
        List<Map<String, Object>> answers = new ArrayList<>();
        for (String json : mapper.selectSubmittedAnswers(surveyId)) {
            try {
                answers.add(JsonUtils.toMap(json));
            } catch (RuntimeException ex) {
                log.warn("[설문] 깨진 응답 JSON 은 집계에서 제외: surveyId={}", surveyId);
            }
        }
        List<QuestionResult> results = new ArrayList<>();
        for (Map<String, Object> q : questions(row)) {
            results.add(aggregate(q, answers));
        }
        return new SurveyResultResponse(summary, answers.size(), results);
    }

    // ------------------------------------------------------------------------
    // [변경] 임시저장 · 제출
    // ------------------------------------------------------------------------

    /** 임시저장: 필수 누락은 허용하지만 입력된 값은 보기·글자 수를 검증한다. 제출 완료분은 수정할 수 없다. */
    @Transactional
    public SurveySummaryResponse saveDraft(Long surveyId, SurveyAnswerRequest request) {
        Long userId = userIdResolver.requireUserId();
        String loginId = currentUserProvider.getLoginId();
        CamelHashMap row = openRow(surveyId, userId);
        String json = JsonUtils.toJson(validate(questions(row), request.answers(), false));
        String mine = row.getString("myStatus");
        if (SUBMITTED.equals(mine)) {
            throw new BusinessException(SurveyErrorCode.ALREADY_SUBMITTED);
        }
        try {
            if (mine == null) {
                mapper.insertResponse(surveyId, userId, json, DRAFT, loginId);
            } else if (mapper.updateDraft(surveyId, userId, json, loginId) != 1) {
                throw new BusinessException(SurveyErrorCode.ALREADY_SUBMITTED);
            }
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(SurveyErrorCode.ALREADY_SUBMITTED);
        }
        log.info("[설문] 임시저장: surveyId={}", surveyId);
        return summary(visibleRow(surveyId), DateTimeUtils.today());
    }

    /**
     * [2 단계] 대상 범위와 실명 설정을 확인한 뒤 작성 중인 내 행만 제거한다.
     * 동시에 제출이 먼저 완료되면 SQL의 DRAFT 조건으로 완료 응답을 보존한다.
     * [사용처] SurveyController.deleteDraft
     */
    @Transactional // 공개·대상 확인과 조건부 삭제를 같은 업무 요청에서 처리한다.
    public void deleteDraft(Long surveyId) {
        Long userId = userIdResolver.requireUserId();
        requireNamedSurvey(visibleRow(surveyId, userId));
        mapper.deleteDraft(surveyId, userId);
    }

    private void requireNamedSurvey(CamelHashMap row) {
        if (!YesNo.N.equals(meta(row).get("anonYn"))) {
            throw new BusinessException(SurveyErrorCode.NOT_FOUND);
        }
    }

    /** 최종 제출: 필수 문항을 모두 검증하고 1인 1회만 허용한다. 제출 후에는 수정·취소할 수 없다. */
    @Transactional
    public SurveySummaryResponse submit(Long surveyId, SurveyAnswerRequest request) {
        Long userId = userIdResolver.requireUserId();
        String loginId = currentUserProvider.getLoginId();
        CamelHashMap row = openRow(surveyId, userId);
        String json = JsonUtils.toJson(validate(questions(row), request.answers(), true));
        String mine = row.getString("myStatus");
        if (SUBMITTED.equals(mine)) {
            throw new BusinessException(SurveyErrorCode.ALREADY_SUBMITTED);
        }
        try {
            if (mine == null) {
                mapper.insertResponse(surveyId, userId, json, SUBMITTED, loginId);
            } else if (mapper.submitDraft(surveyId, userId, json, loginId) != 1) {
                throw new BusinessException(SurveyErrorCode.ALREADY_SUBMITTED);
            }
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(SurveyErrorCode.ALREADY_SUBMITTED);
        }
        log.info("[설문] 제출 완료: surveyId={}", surveyId);
        return summary(visibleRow(surveyId), DateTimeUtils.today());
    }

    // ------------------------------------------------------------------------
    // [내부] 대상 검증 · 변환 · 응답 검증 · 집계
    // ------------------------------------------------------------------------

    private CamelHashMap visibleRow(Long surveyId) {
        return visibleRow(surveyId, userIdResolver.requireUserId());
    }

    private CamelHashMap visibleRow(Long surveyId, Long userId) {
        return mapper.selectSurveys(userId, deptIds(userId, DateTimeUtils.today()), null, surveyId).stream().findFirst()
                .orElseThrow(() -> new BusinessException(SurveyErrorCode.NOT_FOUND));
    }

    /** 대상이며 참여 기간(진행 중)인 설문만 통과시킨다. */
    private CamelHashMap openRow(Long surveyId, Long userId) {
        CamelHashMap row = mapper.selectSurveys(userId, deptIds(userId, DateTimeUtils.today()), null, surveyId).stream().findFirst()
                .orElseThrow(() -> new BusinessException(SurveyErrorCode.NOT_FOUND));
        if (!ING.equals(status(row, DateTimeUtils.today()))) {
            throw new BusinessException(SurveyErrorCode.NOT_OPEN);
        }
        return row;
    }

    private List<Long> deptIds(Long userId, LocalDate today) {
        return mapper.selectUserDeptIds(userId, today);
    }

    private static boolean inTab(SurveySummaryResponse item, String tab) {
        return switch (tab == null ? TAB_OPEN : tab) {
            case TAB_DONE -> SUBMITTED.equals(item.myStatus());
            case TAB_CLOSED -> END.equals(item.status());
            default -> ING.equals(item.status()) && !SUBMITTED.equals(item.myStatus());
        };
    }

    private static String status(CamelHashMap row, LocalDate today) {
        if (today.isBefore(row.getLocalDate("postStartDate"))) {
            return READY;
        }
        return today.isAfter(row.getLocalDate("postEndDate")) ? END : ING;
    }

    private Map<String, Object> meta(CamelHashMap row) {
        try {
            return JsonUtils.toMap(row.getString("metaJson"));
        } catch (RuntimeException ex) {
            return Map.of();
        }
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> questions(CamelHashMap row) {
        Object value = meta(row).get("questions");
        return value instanceof List<?> list ? (List<Map<String, Object>>) list : List.of();
    }

    private SurveySummaryResponse summary(CamelHashMap row, LocalDate today) {
        Map<String, Object> meta = meta(row);
        String status = status(row, today);
        LocalDate end = row.getLocalDate("postEndDate");
        long participants = row.getLong("participantCnt", 0L);
        long targetCount = row.getLong("targetCnt", 0L);
        double rate = targetCount == 0 ? 0 : BigDecimal.valueOf(participants * 100.0 / targetCount).setScale(1, RoundingMode.HALF_UP).doubleValue();
        String myStatus = row.getString("myStatus") == null ? NONE : row.getString("myStatus");
        Object minutes = meta.get("minutes");
        boolean dept = "DEPT".equals(row.getString("scopeCode"));
        String myAnswers = row.getString("myAnswers");
        int answered = myAnswers == null ? 0 : JsonUtils.toMap(myAnswers).size();
        return new SurveySummaryResponse(row.getLong("postId"), row.getString("postTitle", ""), YES.equals(meta.get("anonYn")),
                dept ? "DEPT" : "ALL", dept ? row.getString("deptNm", "") : "전사", row.getLocalDate("postStartDate"), end, status,
                ING.equals(status) ? (int) ChronoUnit.DAYS.between(today, end) : null, questions(row).size(),
                minutes instanceof Number n ? n.intValue() : 0, String.valueOf(meta.getOrDefault("organizer", "")), participants, targetCount, rate,
                myStatus, SUBMITTED.equals(myStatus) ? row.getLocalDateTime("myAt") : null, answered, YES.equals(meta.get("resultOpenYn")));
    }

    /**
     * 문항 정의(SINGLE 단일 선택 / MULTI 복수 선택·최대 maxSelect / TEXT 주관식·최대 maxLength)에 맞춰 응답을 검증·정규화한다.
     * @param requireAll true 면 필수(reqYn=Y) 문항 누락을 거부한다(제출), false 면 허용한다(임시저장)
     */
    private Map<String, Object> validate(List<Map<String, Object>> questions, Map<String, Object> answers, boolean requireAll) {
        Set<String> known = new HashSet<>();
        Map<String, Object> clean = new LinkedHashMap<>();
        for (Map<String, Object> q : questions) {
            String key = String.valueOf(q.get("qNo"));
            known.add(key);
            Object value = answers.get(key);
            boolean required = YES.equals(q.get("reqYn"));
            List<?> opts = q.get("opts") instanceof List<?> list ? list : List.of();
            String type = String.valueOf(q.get("type"));
            Object normalized = switch (type) {
                case "SINGLE" -> value instanceof String s && opts.contains(s) ? s : null;
                case "MULTI" -> multi(value, opts, q.get("maxSelect") instanceof Number n ? n.intValue() : opts.size());
                default -> text(value, q.get("maxLength") instanceof Number n ? n.intValue() : DEFAULT_TEXT_MAX);
            };
            if (normalized == null) {
                if (value != null && !isBlankValue(value)) {
                    throw new BusinessException(SurveyErrorCode.INVALID_ANSWER); // 값이 있는데 형식·보기가 틀린 경우
                }
                if (requireAll && required) {
                    throw new BusinessException(SurveyErrorCode.INVALID_ANSWER);
                }
                continue;
            }
            clean.put(key, normalized);
        }
        if (!known.containsAll(answers.keySet())) {
            throw new BusinessException(SurveyErrorCode.INVALID_ANSWER); // 정의에 없는 문항 번호
        }
        return clean;
    }

    private static boolean isBlankValue(Object value) {
        return value instanceof String s ? s.isBlank() : value instanceof List<?> list && list.isEmpty();
    }

    private static List<String> multi(Object value, List<?> opts, int max) {
        if (!(value instanceof List<?> list) || list.isEmpty() || list.size() > max) {
            return null;
        }
        List<String> picked = new ArrayList<>();
        for (Object item : list) {
            if (!(item instanceof String s) || !opts.contains(s) || picked.contains(s)) {
                return null;
            }
            picked.add(s);
        }
        return picked;
    }

    private static String text(Object value, int max) {
        if (!(value instanceof String s) || s.isBlank() || s.strip().length() > max) {
            return null;
        }
        return s.strip();
    }

    /** 문항 하나를 집계한다. 비율은 해당 문항 응답 인원 기준 소수 첫째 자리, 최다 선택(동률 포함)은 top 표시. */
    /** 문항 하나를 집계한다. 주관식은 답변 목록, 객관식은 선택지별 인원·비율. */
    private static QuestionResult aggregate(Map<String, Object> q, List<Map<String, Object>> answers) {
        String key = String.valueOf(q.get("qNo"));
        String type = String.valueOf(q.get("type"));
        int qNo = q.get("qNo") instanceof Number n ? n.intValue() : 0;
        String title = String.valueOf(q.get("title"));
        if ("TEXT".equals(type)) {
            List<String> texts = textAnswers(key, answers);
            return new QuestionResult(qNo, type, title, texts.size(), List.of(), texts);
        }
        Map<String, Long> counts = new LinkedHashMap<>(); // 선택지 → 고른 횟수 (선택지 순서 유지)
        if (q.get("opts") instanceof List<?> options) {
            options.forEach(option -> counts.put(String.valueOf(option), 0L));
        }
        long answered = countChoices(key, answers, counts);
        return new QuestionResult(qNo, type, title, answered, toItems(counts, answered), List.of());
    }

    /** 비어 있지 않은 주관식 답변을 최대 RESULT_TEXT_LIMIT 건 모은다. */
    private static List<String> textAnswers(String key, List<Map<String, Object>> answers) {
        return answers.stream()
                .map(answer -> answer.get(key))
                .filter(value -> value instanceof String s && !s.isBlank())
                .map(String.class::cast)
                .limit(RESULT_TEXT_LIMIT)
                .toList();
    }

    /** counts 에 선택 횟수를 더하고, 유효한 선택지를 하나라도 고른 응답 인원을 돌려준다. */
    private static long countChoices(String key, List<Map<String, Object>> answers, Map<String, Long> counts) {
        long answered = 0;
        for (Map<String, Object> answer : answers) {
            Object value = answer.get(key);
            List<?> picked = value instanceof List<?> list ? list : value == null ? List.of() : List.of(value);
            boolean any = false;
            for (Object choice : picked) {
                if (counts.containsKey(String.valueOf(choice))) {
                    counts.merge(String.valueOf(choice), 1L, Long::sum);
                    any = true;
                }
            }
            if (any) {
                answered++;
            }
        }
        return answered;
    }

    /** 비율은 응답 인원 기준 소수 첫째 자리, 최다 선택(동률 포함)은 top 표시. */
    private static List<Item> toItems(Map<String, Long> counts, long answered) {
        long max = counts.values().stream().mapToLong(Long::longValue).max().orElse(0);
        return counts.entrySet().stream().map(e -> new Item(e.getKey(), e.getValue(),
                answered == 0 ? 0 : BigDecimal.valueOf(e.getValue() * 100.0 / answered).setScale(1, RoundingMode.HALF_UP).doubleValue(),
                max > 0 && e.getValue() == max)).toList();
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: Controller → 로그인 사용자 → 대상 검증(전사 + 원소속·겸직 부서) → 기간(예정/진행/종료) 검증 → 문항별 응답 검증 → 저장/집계.
 * - 보안 관련: 대상 아닌 설문·예정 설문은 404, 제출 후 수정 불가, 중복 참여는 UNIQUE + DuplicateKey 로 차단, 결과 집계는 응답자 식별 컬럼을 조회하지 않는다,
 *   검증된 값만 JSON 으로 저장(클라이언트가 보낸 임의 키·긴 문자열 거부) → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 설문 등록·마감·결과공개 설정(담당자), 참여 알림, 종료 후 일정 기간이 지난 응답 본문 파기, 집계를 SQL 로 내려 대용량 대응.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 서버 검증: 화면에서 보기를 제한해도 요청은 조작될 수 있으므로 서버가 보기·필수·글자 수를 다시 확인한다.
 * 2) 익명 집계: 누가 무엇을 답했는지가 아니라 보기별 건수·비율만 계산하므로 응답자 정보를 조회하지 않는다.
 * ============================================================================
 */
