package com.ruda.wcp.module.devportal.work.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.time.YearMonth;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.auth.mapper.AuthMapper;
import com.ruda.wcp.module.devportal.DevPortalErrorCode;
import com.ruda.wcp.module.devportal.support.service.DevEnvironment;
import com.ruda.wcp.module.devportal.support.dto.DevPage;
import com.ruda.wcp.module.devportal.work.dto.DevWorkSearch;
import com.ruda.wcp.module.devportal.work.dto.DevWorkResponses.Widget;
import com.ruda.wcp.module.devportal.work.dto.DevWorkResponses.WidgetCode;
import com.ruda.wcp.module.devportal.support.service.DeveloperChecker;
import com.ruda.wcp.module.devportal.work.dto.DevWorkRequests;
import com.ruda.wcp.module.devportal.work.dto.DevWorkResponses;
import com.ruda.wcp.module.devportal.work.mapper.DevWorkMapper;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import com.ruda.wcp.global.security.UserIdResolver;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.work.service.DevWorkService
 * 프로그램 목적: 개발자 포털의 "개발 홈"(DVP_HOME), "내 할 일"(DVP_MY_TASK), "개발 일정"(DVP_DEV_SCHEDULE)을 처리한다.
 *  - 업무 설명: 개발자 본인의 작업·결함·PR 검토·표준 신청 보완 요청을 기한과 상태로 조회·관리하고,
 *               프로젝트 개발 완료·통합테스트·검수·배포 일정과 최근 빌드 결과를 보여 준다. 빌드·일정은 외부 연동 없이 입력값을 보관한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 개발 홈 요약  2) 내 할 일 조회·등록·상태 변경  3) 월별 개발 일정  4) 일정·빌드 등록(관리자)
 * 코딩 순서 : ① 개발자 권한 확인 → ② 로그인 사용자 PK → ③ 본인 조건으로 조회·변경 → ④ 응답 변환
 *  - 책임      : 개발 작업·일정 업무 규칙 (SQL 은 DevWorkMapper)
 *  - 허용 의존 : global, module.devportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class DevWorkService {

    /** 개발 홈에서 다가오는 일정으로 보는 기간(일)과 최근 빌드 표시 건수. */
    private static final int UPCOMING_DAYS = 14;
    private static final int RECENT_BUILD_COUNT = 5;
    private static final String TYPE_PR_REVIEW = "PR_REVIEW";

    private final DevWorkMapper mapper;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)
    private final DeveloperChecker developerChecker;
    private final AdministratorChecker administratorChecker;
    private final AuthMapper authMapper;
    private final DevEnvironment environment;

    private static final String HOME_MENU = "DVP_HOME";

    @Value("${wcp.devportal.jira.schedule-url:}")
    private String jiraScheduleUrl;

    @Value("${wcp.devportal.jira.issue-url:}")
    private String jiraIssueUrl;

    /**
     * 메소드명 : getHome
     * 하는 일  : 개발 홈 요약(오늘 마감·기한 초과·PR 검토 대기 건수, 다가오는 14일 일정, 최근 빌드 5건)을 반환한다.
     * <pre>[사용처] DevWorkController.getHome</pre>
     */
    public DevWorkResponses.Home getHome(String month, Set<WidgetCode> requested) {
        String loginId = developerChecker.requireDeveloper(HOME_MENU);
        Long userId = userIdResolver.requireUserId(loginId);
        String env = environment.requireCurrent(null);
        LocalDate today = DateTimeUtils.today();
        YearMonth selected = resolveMonth(month, today);
        Instant asOf = Instant.now();
        Set<WidgetCode> active = requested == null ? Set.of(WidgetCode.TASK, WidgetCode.PR, WidgetCode.STD,
                WidgetCode.BUILD, WidgetCode.DUE) : requested;

        CamelHashMap counts = mapper.selectHomeTaskCounts(userId, today, weekEnd(today));
        var taskCounts = new DevWorkResponses.TaskCounts(counts.getInt("todayDueCnt", 0), counts.getInt("overdueCnt", 0),
                counts.getInt("weekDueCnt", 0), counts.getInt("noDueCnt", 0));
        int prOpen = mapper.countOpenByType(userId, TYPE_PR_REVIEW);
        String userName = authMapper.findByLoginId(loginId).map(row -> row.getString("userNm")).orElse(null);
        var summary = new DevWorkResponses.Summary(userName, taskCounts.todayDueCnt(), taskCounts.overdueCnt(), prOpen);
        List<DevWorkResponses.Milestone> upcoming = mapper.selectMilestones(today, today.plusDays(UPCOMING_DAYS)).stream()
                .filter(row -> !"DONE".equals(row.getString("statusCode"))).map(DevWorkResponses.Milestone::from).toList();
        List<DevWorkResponses.Build> builds = active.contains(WidgetCode.BUILD)
                ? mapper.selectRecentBuilds(RECENT_BUILD_COUNT).stream().map(DevWorkResponses.Build::from).toList() : List.of();
        var widgets = new ArrayList<Widget<?>>();
        for (WidgetCode code : WidgetCode.values()) {
            if (active.contains(code)) {
                widgets.add(widget(code, asOf, userId, today, selected, env, taskCounts, prOpen, builds, upcoming));
            }
        }
        return new DevWorkResponses.Home(summary.todayDueCnt(), summary.overdueCnt(), prOpen, upcoming, builds,
                asOf, env, selected, summary, widgets,
                new DevWorkResponses.Links(safeJiraUrl(jiraScheduleUrl), safeJiraUrl(jiraIssueUrl)));
    }

    private Widget<?> widget(WidgetCode code, Instant asOf, Long userId, LocalDate today, YearMonth month, String env,
            DevWorkResponses.TaskCounts counts, int prOpen, List<DevWorkResponses.Build> builds,
            List<DevWorkResponses.Milestone> upcoming) {
        return switch (code) {
            case TASK -> Widget.of(code, asOf, counts.todayDueCnt() + counts.overdueCnt()
                    + counts.weekDueCnt() + counts.noDueCnt() == 0, counts);
            case PR -> Widget.of(code, asOf, prOpen == 0, new DevWorkResponses.PrCounts(prOpen));
            case STD -> standardWidget(asOf, userId);
            case BUILD -> Widget.of(code, asOf, builds.isEmpty(),
                    new DevWorkResponses.BuildItems(builds.stream().map(build -> DevWorkResponses.BuildRow.from(build, env)).toList()));
            case DUE -> dueWidget(asOf, userId, today, month);
            case MS -> Widget.of(code, asOf, upcoming.isEmpty(), upcoming);
        };
    }

    private Widget<?> standardWidget(Instant asOf, Long userId) {
        CamelHashMap counts = mapper.selectHomeStandardCounts(userId);
        int supplements = counts.getInt("suppCnt", 0);
        int reviewing = counts.getInt("reviewCnt", 0);
        CamelHashMap latest = supplements == 0 ? null : mapper.selectLatestSupplement(userId);
        var reviewedAt = latest == null ? null : latest.getLocalDateTime("reviewedAt");
        return Widget.of(WidgetCode.STD, asOf, supplements + reviewing == 0,
                new DevWorkResponses.StandardCounts(supplements, reviewing, latest == null ? null : latest.getString("reviewComment"),
                        reviewedAt == null ? null : reviewedAt.atZone(DateTimeUtils.ZONE_SEOUL).toInstant()));
    }

    private Widget<?> dueWidget(Instant asOf, Long userId, LocalDate today, YearMonth month) {
        var condition = new DevWorkSearch.Tasks();
        condition.setTab("TASK");
        condition.setIncludeOverdue("Y");
        condition.setSize(10);
        DevPage<DevWorkResponses.TaskRow> page = taskPage(userId, condition, today, month);
        var items = new DevWorkResponses.DueItems(page.list(), (int) (page.total() - page.list().size()));
        return Widget.of(WidgetCode.DUE, asOf, page.total() == 0, items);
    }

    public DevPage<DevWorkResponses.TaskRow> getTaskPage(DevWorkSearch.Tasks condition) {
        Long userId = userIdResolver.requireUserId(developerChecker.requireDeveloper(HOME_MENU));
        LocalDate today = DateTimeUtils.today();
        return taskPage(userId, condition, today, resolveMonth(condition.getMonth(), today));
    }

    private DevPage<DevWorkResponses.TaskRow> taskPage(Long userId, DevWorkSearch.Tasks condition, LocalDate today, YearMonth month) {
        String tab = condition.getTab() == null ? "TASK" : condition.getTab().toUpperCase(Locale.ROOT);
        var filter = new DevWorkSearch.TaskFilter(condition, tab, month.atDay(1), month.atEndOfMonth(), today, weekEnd(today));
        return DevPage.from(PageResponse.ofLoaded(mapper.countTaskPage(userId, filter), condition,
                () -> mapper.selectTaskPage(userId, filter).stream()
                        .map(row -> DevWorkResponses.TaskRow.from(DevWorkResponses.Task.from(row, today))).toList()));
    }

    public DevWorkResponses.TaskDetail getTask(Long taskId) {
        Long userId = userIdResolver.requireUserId(developerChecker.requireDeveloper(HOME_MENU));
        CamelHashMap row = mapper.findMyTask(userId, taskId);
        if (row == null) {
            throw new BusinessException(DevPortalErrorCode.TASK_NOT_FOUND);
        }
        return DevWorkResponses.TaskDetail.from(DevWorkResponses.Task.from(row, DateTimeUtils.today()));
    }

    public DevPage<DevWorkResponses.BuildRow> getBuilds(DevWorkSearch.Builds condition) {
        developerChecker.requireDeveloper(HOME_MENU);
        String env = environment.requireCurrent(condition.getEnv());
        return DevPage.from(PageResponse.ofLoaded(mapper.countBuilds(condition), condition,
                () -> mapper.selectBuildPage(condition).stream()
                        .map(row -> DevWorkResponses.BuildRow.from(DevWorkResponses.Build.from(row), env)).toList()));
    }

    private YearMonth resolveMonth(String month, LocalDate today) {
        YearMonth current = YearMonth.from(today);
        YearMonth selected = month == null ? current : DateTimeUtils.parseYearMonth(month)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.INVALID_INPUT));
        if (selected.isBefore(current.minusMonths(12)) || selected.isAfter(current.plusMonths(3))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return selected;
    }

    private LocalDate weekEnd(LocalDate today) {
        return today.plusDays(7L - today.getDayOfWeek().getValue());
    }

    private String safeJiraUrl(String configured) {
        if (StringUtils.isBlank(configured)) {
            return null;
        }
        try {
            java.net.URI uri = java.net.URI.create(configured);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && uri.getUserInfo() == null
                    ? uri.toASCIIString() : null;
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * 메소드명 : getMyTasks
     * 하는 일  : 내 할 일 목록. 미완료 먼저, 기한이 빠른 순이며 기한 초과 여부(overdue)를 함께 돌려준다.
     * @param status 상태 필터(없으면 전체)
     * @param type   유형 필터(없으면 전체)
     * <pre>[사용처] DevWorkController.getMyTasks</pre>
     */
    public List<DevWorkResponses.Task> getMyTasks(String status, String type) {
        Long userId = userIdResolver.requireUserId(developerChecker.requireDeveloper(HOME_MENU));
        LocalDate today = DateTimeUtils.today();
        return mapper.selectMyTasks(userId, StringUtils.trimToNull(status), StringUtils.trimToNull(type)).stream()
                .map(row -> DevWorkResponses.Task.from(row, today)).toList();
    }

    /**
     * 메소드명 : createTask
     * 하는 일  : 내 할 일을 등록한다. 담당자는 로그인 사용자로 고정한다.
     * <pre>[사용처] DevWorkController.createTask</pre>
     */
    @Transactional
    public DevWorkResponses.Task createTask(DevWorkRequests.TaskCreate request) {
        String loginId = developerChecker.requireDeveloper(HOME_MENU);
        Long userId = userIdResolver.requireUserId(loginId);
        CamelHashMap values = new CamelHashMap().set("assigneeId", userId).set("taskTypeCode", request.type())
                .set("title", request.title().trim()).set("dueDate", request.dueDate())
                .set("refNote", StringUtils.trimToNull(request.refNote())).set("loginId", loginId);
        mapper.insertTask(values);
        return DevWorkResponses.Task.from(mapper.findMyTask(userId, values.getLong("taskId")), DateTimeUtils.today());
    }

    /**
     * 메소드명 : changeTaskStatus
     * 하는 일  : 내 할 일의 상태(TODO·IN_PROGRESS·DONE)를 바꾼다. 남의 할 일은 존재 여부를 알리지 않고 404 로 응답한다.
     * @throws BusinessException DVP_011 할 일 없음
     * <pre>[사용처] DevWorkController.changeTaskStatus</pre>
     */
    @Transactional
    public DevWorkResponses.Task changeTaskStatus(Long taskId, DevWorkRequests.TaskStatus request) {
        String loginId = developerChecker.requireDeveloper(HOME_MENU);
        Long userId = userIdResolver.requireUserId(loginId);
        if (mapper.updateTaskStatus(userId, taskId, request.status(), loginId) == 0) {
            throw new BusinessException(DevPortalErrorCode.TASK_NOT_FOUND);
        }
        return DevWorkResponses.Task.from(mapper.findMyTask(userId, taskId), DateTimeUtils.today());
    }

    /**
     * 메소드명 : getSchedule
     * 하는 일  : 월별 개발 일정. 내 할 일은 마감일 기준, 프로젝트 마일스톤은 일정일 기준으로 모아 준다.
     * @param month yyyy-MM
     * @throws BusinessException COM_400 월 형식 오류
     * <pre>[사용처] DevWorkController.getSchedule</pre>
     */
    public DevWorkResponses.Schedule getSchedule(String month) {
        Long userId = userIdResolver.requireUserId(developerChecker.requireDeveloper());
        YearMonth value = DateTimeUtils.parseYearMonth(month)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.INVALID_INPUT));
        LocalDate today = DateTimeUtils.today();
        List<DevWorkResponses.Task> tasks = mapper.selectTasksInRange(userId, value.atDay(1), value.atEndOfMonth()).stream()
                .map(row -> DevWorkResponses.Task.from(row, today)).toList();
        List<DevWorkResponses.Milestone> milestones = mapper.selectMilestones(value.atDay(1), value.atEndOfMonth()).stream()
                .map(DevWorkResponses.Milestone::from).toList();
        return new DevWorkResponses.Schedule(month, tasks, milestones);
    }

    /**
     * 메소드명 : createMilestone
     * 하는 일  : 프로젝트 개발 일정(개발 완료·통합테스트·검수·배포)을 등록한다. 최고관리자만 가능하다.
     * @throws BusinessException COM_403 권한 없음
     * <pre>[사용처] DevWorkController.createMilestone</pre>
     */
    @Transactional
    public DevWorkResponses.Milestone createMilestone(DevWorkRequests.MilestoneCreate request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap values = new CamelHashMap().set("projectName", request.projectName().trim()).set("msTypeCode", request.type())
                .set("title", request.title().trim()).set("msDate", request.date()).set("loginId", loginId);
        mapper.insertMilestone(values);
        return new DevWorkResponses.Milestone(values.getLong("msId"), request.projectName().trim(), request.type(),
                request.title().trim(), request.date(), "PLANNED");
    }

    /**
     * 메소드명 : createBuild
     * 하는 일  : 빌드 결과를 등록한다(외부 CI 연동 없이 입력값 보관). 최고관리자만 가능하다.
     * @throws BusinessException COM_403 권한 없음
     * <pre>[사용처] DevWorkController.createBuild</pre>
     */
    @Transactional
    public DevWorkResponses.Build createBuild(DevWorkRequests.BuildCreate request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap values = new CamelHashMap().set("projectName", request.projectName().trim()).set("buildNo", request.buildNo().trim())
                .set("statusCode", request.status()).set("finishedAt", request.finishedAt())
                .set("detail", StringUtils.trimToNull(request.detail())).set("loginId", loginId);
        mapper.insertBuild(values);
        return new DevWorkResponses.Build(values.getLong("buildId"), request.projectName().trim(), request.buildNo().trim(),
                request.status(), request.finishedAt(), StringUtils.trimToNull(request.detail()));
    }

}

/* ============================================================================
 * [코드 리뷰] 개발 작업·일정 서비스. 데이터 흐름: Controller → 개발자 권한 → 로그인 사용자 → 본인 조건 조회·변경 → 응답.
 * - 보안 관련: 할 일 담당자를 서버에서 고정, 본인 것만 조회·변경(IDOR 방지), 일정·빌드 등록은 관리자만 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 빌드·PR 상태는 사람이 입력한 값이다. 외부 CI·형상관리 연동은 별도 승인·설계가 필요하다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 본인 조건 SQL: 모든 할 일 쿼리에 assignee_id = 로그인 사용자 조건이 들어가 다른 사람의 할 일을 볼 수도 바꿀 수도 없다.
 * 2) 기한 초과 계산: 서버가 오늘 날짜(서울 시간)와 비교해 overdue 를 내려 주므로 화면은 표시만 하면 된다.
 * ============================================================================
 */
