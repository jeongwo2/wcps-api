package com.ruda.wcp.module.adminportal.dashboard.dto;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.ruda.wcp.global.api.CardStatus;
import com.ruda.wcp.module.mywork.schedule.dto.response.PersonalScheduleResponse;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos
 * 프로그램 목적: 관리자 홈(GET /api/admin/home) 응답 모음. 설계서 DASH_AdminDashboard.md
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성 (KPI·이상 징후·처리 대기·일정·변경 이력·오류 요약·카드 상태)
 * ============================================================================
 */
public final class AdminHomeDtos {

    private AdminHomeDtos() {
    }

    /** 급한 정도. 선언 순서가 곧 정렬 순서다. */
    public enum Severity {
        URGENT, HIGH, WARN, PLAN
    }

    /** 이상 징후 종류. */
    public enum IssueType {
        BATCH_FAIL, INTEGRATION_FAIL, ACCOUNT_LOCKED, PII_NO_REASON, PASSWORD_EXPIRING, NOTICE_RESERVED
    }

    /** 상단 KPI 카드 숫자. */
    public record Kpi(Integer loginUserCnt, Integer loginUserYesterdayCnt, Integer lockedCnt, Integer lockedTodayCnt,
            Integer batchFailCnt, Integer noReasonCnt, Integer authChangeCnt) {
    }

    /** 원인 패널에 "이름: 값" 으로 보여 줄 한 줄. */
    public record Fact(String label, String value) {
    }

    /** 이상 징후 1건. refId 는 조치 API 에 넘기는 값(실행 ID·사용자 ID 등)이며 묶음 항목은 null. */
    public record Issue(IssueType type, Severity severity, Long refId, String title, String cause, String traceId,
            LocalDateTime occurredAt, List<Fact> facts) {
    }

    /** 내 처리 대기. null 은 아직 저장하는 곳이 없는 업무(소명 검토·게시 승인). */
    public record MyPending(Long approval, Integer inquiry, Integer explainReview, Integer postReview) {
    }

    /** 최근 주요 변경 1건. 이름·사용자 ID 는 마스킹된 값이다. */
    public record Change(LocalDateTime changedAt, String targetType, String target, String action, String actor) {
    }

    /** 오류코드별 최근 오류. */
    public record ErrorSummary(String errorCode, int count, LocalDateTime lastOccurredAt) {
    }

    /** 관리자 홈 전체 응답. pending·todayLogins·recentErrors 는 기존 화면이 쓰는 항목이라 그대로 둔다. */
    public record Home(DashboardDtos.Pending pending, Integer todayLogins, List<DashboardDtos.RecentError> recentErrors,
            LocalDateTime asOf, Kpi kpi, List<Issue> issues, MyPending myPending,
            List<PersonalScheduleResponse> schedules, List<Change> changes, List<ErrorSummary> errors,
            Map<String, CardStatus> cards) {
    }
}

/* ============================================================================
 * [코드 리뷰] 응답 모양만 정의한다. 데이터 흐름: AdminHomeService → Home → CommonResponse.
 *
 * [초보자 핵심 개념 2가지]
 * 1) record: 값만 담는 불변 객체를 한 줄로 만드는 문법. 생성자·조회 메서드가 자동으로 생긴다.
 * 2) enum 순서: enum 은 선언 순서로 비교되므로 Severity 를 급한 순서로 적으면 정렬에 그대로 쓸 수 있다.
 * ============================================================================
 */
