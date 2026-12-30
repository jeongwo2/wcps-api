package com.ruda.wcp.module.adminportal.dashboard.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.ruda.wcp.global.api.CardLoader;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.Change;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.ErrorSummary;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.Home;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.Issue;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.Kpi;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos.MyPending;
import com.ruda.wcp.module.adminportal.dashboard.dto.DashboardDtos;
import com.ruda.wcp.module.adminportal.dashboard.mapper.AdminDashboardMapper;
import com.ruda.wcp.module.adminportal.dashboard.mapper.AdminHomeMapper;
import com.ruda.wcp.module.mywork.schedule.dto.response.PersonalScheduleResponse;
import com.ruda.wcp.module.mywork.schedule.service.PersonalScheduleService;
import com.ruda.wcp.module.platform.approval.service.DraftSubmissionService;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.dashboard.service.AdminHomeService
 * 프로그램 목적: 관리자가 로그인 후 처음 보는 홈의 요약을 한 번에 만든다. 설계서 DASH_AdminDashboard.md
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) KPI 숫자 2) 급한 순 이상 징후 3) 처리 대기·일정·변경 이력·오류
 * 코딩 순서 : 관리자 확인 → 카드별 조회 → 이상 징후 모으기 → 정렬 → 응답
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성 (AdminDashboardService.getHome 을 옮기고 확장)
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class AdminHomeService {

    static final int PASSWORD_EXPIRE_WITHIN_DAYS = 14;
    private static final int RECENT_ERROR_COUNT = 5;
    private static final int CARD_ROW_COUNT = 3;
    private static final int LOCKED_USER_COUNT = 10;
    private static final int RECENT_BATCH_COUNT = 7;
    private static final int ERROR_LOOKBACK_DAYS = 7;

    private final AdminHomeMapper homeMapper;
    private final AdminDashboardMapper dashboardMapper;
    private final AdministratorChecker administratorChecker;
    private final DraftSubmissionService draftSubmissionService;
    private final PersonalScheduleService personalScheduleService;

    /**
     * 메소드명 : getHome
     * 하는 일  : 관리자 홈 요약을 만든다. 카드 하나가 실패해도 나머지는 그대로 돌려준다.
     * @return 관리자 홈 응답. 실패한 카드는 cards 값이 ERROR 이고 해당 항목이 null
     * @throws com.ruda.wcp.global.exception.BusinessException 최고관리자가 아니면 403
     * <pre>
     *  [사용처] AdminDashboardController.getHome
     * </pre>
     */
    // [3 단계] [주의] 트랜잭션을 걸지 않는다. 한 트랜잭션으로 묶으면 카드 1개의 실패가 전체를 롤백 상태로 만든다(읽기 전용이라 묶을 필요도 없다).
    public Home getHome() {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        LocalDateTime from = today.atStartOfDay();
        LocalDateTime to = DateTimeUtils.startOfNextDay(today);
        CardLoader loader = new CardLoader();

        // 1) 기존 화면이 쓰는 처리 대기·로그인 건수·최근 오류
        DashboardDtos.Pending pending = loader.load("pending", () -> DashboardDtos.Pending.from(dashboardMapper.countPending()));
        Integer todayLogins = loader.load("todayLogins", () -> dashboardMapper.countLoginsOn(today, today.plusDays(1)));
        List<DashboardDtos.RecentError> recentErrors = loader.load("recentErrors",
                () -> dashboardMapper.selectRecentErrors(RECENT_ERROR_COUNT).stream().map(DashboardDtos.RecentError::from).toList());

        // 2) 이상 징후와 KPI (같은 조회 결과를 함께 쓴다)
        List<Issue> issues = new ArrayList<>();
        Kpi kpi = collectIssuesAndKpi(loader, issues, today);
        issues.sort(Comparator.comparing(Issue::severity)
                .thenComparing(Issue::occurredAt, Comparator.nullsLast(Comparator.reverseOrder())));

        // 3) 내 처리 대기·오늘 일정·변경 이력·오류 요약
        Long approval = loader.load("approval", () -> draftSubmissionService.waitSummary().total());
        MyPending myPending = new MyPending(approval, pending == null ? null : pending.inquiries(), null, null);
        List<PersonalScheduleResponse> schedules = loader.load("schedules",
                () -> personalScheduleService.list(YearMonth.from(today).toString()).stream()
                        .filter(item -> today.equals(item.date())).toList());
        List<Change> changes = loader.load("changes",
                () -> homeMapper.selectRecentChanges(CARD_ROW_COUNT).stream().map(AdminIssueFactory::change).toList());
        List<ErrorSummary> errors = loader.load("errors", () -> selectErrors(today));

        return new Home(pending, todayLogins, recentErrors, DateTimeUtils.now(), kpi, issues, myPending, schedules,
                changes, errors, loader.cards());
    }

    /** 이상 징후를 issues 에 담고 KPI 숫자를 돌려준다. */
    private Kpi collectIssuesAndKpi(CardLoader loader, List<Issue> issues, LocalDate today) {
        LocalDateTime from = today.atStartOfDay();
        LocalDateTime to = DateTimeUtils.startOfNextDay(today);

        Integer loginUsers = loader.load("loginUsers", () -> homeMapper.countLoginUsers(from, to));
        Integer yesterdayUsers = loader.load("loginUsersYesterday",
                () -> homeMapper.countLoginUsers(today.minusDays(1).atStartOfDay(), from));
        CamelHashMap locked = loader.load("locked", () -> lockedIssues(issues, from));
        List<Issue> batches = loader.load("batch", () -> batchIssues(from, to));
        List<CamelHashMap> noReason = loader.load("piiNoReason", () -> homeMapper.selectPiiNoReason(from, to));
        Integer authChanges = loader.load("authChanges", () -> homeMapper.countAuthorityChanges(from, to));

        addAll(issues, batches);
        addAll(issues, loader.load("integration",
                () -> homeMapper.selectIntegrationFailures(from, to).stream().map(AdminIssueFactory::integrationFail).toList()));
        if (noReason != null && !noReason.isEmpty()) {
            issues.add(AdminIssueFactory.piiNoReason(noReason));
        }
        addAll(issues, loader.load("passwordExpiring", () -> passwordIssues(today)));
        addAll(issues, loader.load("notices", () -> homeMapper.selectReservedNotices(DateTimeUtils.now(), CARD_ROW_COUNT)
                .stream().map(AdminIssueFactory::noticeReserved).toList()));

        return new Kpi(loginUsers, yesterdayUsers,
                locked == null ? null : locked.getInt("totalCount", 0),
                locked == null ? null : locked.getInt("todayCount", 0),
                batches == null ? null : batches.size(),
                noReason == null ? null : noReason.stream().mapToInt(row -> row.getInt("totalCount", 0)).sum(),
                authChanges);
    }

    private CamelHashMap lockedIssues(List<Issue> issues, LocalDateTime todayStart) {
        CamelHashMap summary = homeMapper.selectLockedSummary(todayStart);
        homeMapper.selectLockedUsers(LOCKED_USER_COUNT).forEach(row -> issues.add(AdminIssueFactory.accountLocked(row)));
        return summary;
    }

    private List<Issue> batchIssues(LocalDateTime from, LocalDateTime to) {
        return homeMapper.selectFailedBatches(from, to).stream()
                .map(row -> AdminIssueFactory.batchFail(row,
                        homeMapper.selectRecentBatchStatuses(row.getLong("jobId"), RECENT_BATCH_COUNT)))
                .toList();
    }

    /** 만료일 = 변경일 + 주기. 만료일이 오늘 ~ 14일 뒤인 계정은 변경일이 (오늘-주기) ~ (오늘-주기+14) 이다. */
    private List<Issue> passwordIssues(LocalDate today) {
        Integer cycleDays = homeMapper.selectPasswordChangeCycle();
        if (cycleDays == null || cycleDays <= 0) {
            return List.of(); // 주기가 0 이면 만료를 쓰지 않는 정책
        }
        LocalDate firstChanged = today.minusDays(cycleDays);
        int count = homeMapper.countPasswordChangedBetween(firstChanged.atStartOfDay(),
                firstChanged.plusDays(PASSWORD_EXPIRE_WITHIN_DAYS + 1L).atStartOfDay());
        return count == 0 ? List.of() : List.of(AdminIssueFactory.passwordExpiring(count, PASSWORD_EXPIRE_WITHIN_DAYS));
    }

    private List<ErrorSummary> selectErrors(LocalDate today) {
        return homeMapper.selectErrorSummaries(today.minusDays(ERROR_LOOKBACK_DAYS).atStartOfDay(), CARD_ROW_COUNT).stream()
                .map(row -> new ErrorSummary(row.getString("errorCode"), row.getInt("totalCount", 0),
                        row.getLocalDateTime("lastAt")))
                .toList();
    }

    private void addAll(List<Issue> issues, List<Issue> found) {
        if (found != null) {
            issues.addAll(found);
        }
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: Controller → getHome → 카드별 조회(CardLoader) → AdminIssueFactory → 급한 순 정렬 → Home.
 * TODO:[개선안] 카드를 순서대로 조회한다. 응답이 느려지면 병렬 조회를 검토한다(로그인 사용자 정보 전달 필요).
 *
 * [초보자 핵심 개념 2가지]
 * 1) Supplier<T>: "나중에 실행할 조회"를 인자로 넘기는 방식. CardLoader 가 실행과 예외 처리를 한 곳에서 맡는다.
 * 2) Comparator.thenComparing: 급한 정도가 같으면 발생 시각 최신순으로 한 번 더 정렬한다.
 * ============================================================================
 */
