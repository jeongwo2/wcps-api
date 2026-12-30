package com.ruda.wcp.module.portal.home.dto;

import com.ruda.wcp.module.portal.dto.PortalDtos;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import com.ruda.wcp.global.api.CardStatus;
import com.ruda.wcp.module.content.notification.dto.response.PortalMessageResponse;
import com.ruda.wcp.module.mywork.attendance.dto.response.AttendanceResponse;
import com.ruda.wcp.module.mywork.leave.dto.response.LeaveBalanceResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.home.dto.PortalHomeDtos
 * 프로그램 목적: 일반사용자 홈(DASH_HomeDashboard.md)의 요청·응답 모음
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성
 * ============================================================================
 */
public final class PortalHomeDtos {

    private PortalHomeDtos() {
    }

    /** 홈 위젯 ID. 화면 설정의 순서·숨김 값으로 쓴다. */
    public enum HomeWidget {
        ATTENDANCE, APPROVALS, SCHEDULES, NEWS, NOTIFICATIONS, FREQUENT, FAVORITES, WEATHER, EXCHANGE
    }

    /** 먼저 할 일 종류. */
    public enum GreetingType {
        URGENT_APPROVAL, DELAYED_APPROVAL, SCHEDULE
    }

    /** 인사말 아래 "먼저 할 일" 1개. */
    public record GreetingItem(GreetingType type, String label) {
    }

    /** 내 차례인 결재 문서 1건. businessDays 는 상신 후 지난 영업일 수(D+n). */
    public record HomeApproval(Long id, String title, boolean urgent, String drafterName, LocalDate createdAt,
            int businessDays, boolean proxy) {
    }

    /** 공지 1건. */
    public record HomeNotice(Long id, String category, String title, boolean pinned, boolean urgent, boolean newNotice,
            boolean read, LocalDateTime createdAt) {
    }

    /** 오늘 일정·할 일 1건. time 이 없으면 종일. */
    public record HomeSchedule(Long id, String kind, String title, String time, boolean done) {
    }

    /** 자주 찾는 업무 1개. */
    public record FrequentMenu(Long menuId, String menuCode, String menuName, String menuUrl) {
    }

    /** 자주 찾는 업무. basis=DEFAULT 는 접속 기록 집계가 아닌 기본 목록이라는 뜻. */
    public record FrequentMenus(String basis, List<FrequentMenu> items) {
    }

    /** 홈 화면 개인 설정. 저장 요청에서 null 인 항목은 기존 값을 유지한다. */
    public record HomePreference(
            @Size(max = 20) List<@NotNull HomeWidget> widgets,
            @Size(max = 20) List<@NotNull HomeWidget> hiddenWidgets,
            @Size(min = 1, max = 4) List<@NotNull @Pattern(regexp = "[A-Z]{3}(\\(100\\))?") String> currencies,
            @Pattern(regexp = "[A-Z0-9_]{1,20}") String weatherSite) {
    }

    /** 개인 설정 저장 요청. */
    public record PreferenceRequest(@NotNull @Valid HomePreference home) {
    }

    /** 홈 전체 응답. 조회에 실패한 항목은 null 이고 cards 값이 ERROR. */
    public record Home(LocalDateTime asOf, List<GreetingItem> greetingItems, AttendanceResponse attendance,
            LeaveBalanceResponse leave, Long waitingApprovalCount, List<HomeApproval> waitingApprovals,
            List<HomeSchedule> todaySchedules, List<HomeNotice> notices, List<HomeNotice> news,
            Long unreadNotificationCount, List<PortalMessageResponse> notifications,
            List<PortalDtos.Favorite> favorites, FrequentMenus frequentMenus, HomePreference preferences,
            Map<String, CardStatus> cards) {
    }
}

/* ============================================================================
 * [코드 리뷰] 요청·응답 모양만 정의한다. 검증 규칙은 요청 record 에 선언한다.
 *
 * [초보자 핵심 개념] 1) record: 값만 담는 불변 객체. 2) List<@NotNull ...>: 목록 안의 원소 하나하나를 검증한다.
 * ============================================================================
 */
