package com.ruda.wcp.module.portal.home.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.ruda.wcp.global.api.CardLoader;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.auth.dto.response.AuthMenuItem;
import com.ruda.wcp.module.auth.service.AuthService;
import com.ruda.wcp.module.content.notice.dto.request.NoticePortalSearchRequest;
import com.ruda.wcp.module.content.notice.dto.response.NoticePortalPageResponse;
import com.ruda.wcp.module.content.notice.dto.response.NoticePortalResponse;
import com.ruda.wcp.module.content.notice.service.NoticePortalService;
import com.ruda.wcp.module.content.notification.dto.response.PortalMessageResponse;
import com.ruda.wcp.module.content.notification.service.PortalMessageService;
import com.ruda.wcp.module.mywork.attendance.service.AttendanceService;
import com.ruda.wcp.module.mywork.leave.service.LeaveService;
import com.ruda.wcp.module.platform.approval.dto.response.WaitingApprovalResponse;
import com.ruda.wcp.module.platform.approval.service.ApprovalService;
import com.ruda.wcp.global.security.LoginUserResolver;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.FrequentMenu;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.FrequentMenus;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.GreetingItem;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.GreetingType;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.Home;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.HomeApproval;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.HomeNotice;
import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos.HomeSchedule;
import com.ruda.wcp.module.portal.favorite.service.FavoriteService;
import com.ruda.wcp.module.portal.home.mapper.PortalMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.home.service.PortalHomeDashboardService
 * 프로그램 목적: 일반사용자가 로그인 후 처음 보는 홈의 위젯 데이터를 한 번에 만든다. 설계서 DASH_HomeDashboard.md
 *  - 업무 규칙은 새로 만들지 않고 각 업무 화면의 Service 를 그대로 부른다(홈과 업무 화면의 숫자가 같아야 한다).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 출퇴근·연차·결재·일정 2) 공지·알림 3) 즐겨찾기·자주 찾는 업무 4) 먼저 할 일
 * 코딩 순서 : 카드별 조회 → 먼저 할 일 고르기 → 응답
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    최초작성 (PortalHomeService.getHome 을 옮기고 확장, 공지에 공개 대상·게시 기간 적용)
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
public class PortalHomeDashboardService {

    private static final int APPROVAL_COUNT = 3;
    private static final int NEWS_COUNT = 5;
    private static final int NOTIFICATION_COUNT = 3;
    private static final int DELAYED_BUSINESS_DAYS = 3;
    private static final String BASIS_DEFAULT = "DEFAULT";
    private static final List<String> DEFAULT_MENU_CODES =
            List.of("MYW_ATT", "MYW_LEAVE", "APR_REQ_SUB", "USR_MEET_RSV", "CDV_ORG_DIR");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final PortalMapper mapper;
    private final LoginUserResolver userResolver;
    private final AttendanceService attendanceService;
    private final LeaveService leaveService;
    private final ApprovalService approvalService;
    private final NoticePortalService noticeService;
    private final PortalMessageService messageService;
    private final FavoriteService favoriteService;
    private final AuthService authService;
    private final HomePreferenceService preferenceService;

    /**
     * 메소드명 : getHome
     * 하는 일  : 로그인 사용자 본인의 홈 위젯 데이터를 만든다. 위젯 1개가 실패해도 나머지는 돌려준다.
     * @return 홈 응답. 실패한 위젯은 cards 값이 ERROR 이고 해당 항목이 null
     * @throws com.ruda.wcp.global.exception.BusinessException 인증 사용자가 아닌 경우
     * <pre>[사용처] PortalHomeController.home</pre>
     */
    // [3 단계] [주의] 트랜잭션을 걸지 않는다(CardLoader 참고). 각 업무 Service 가 자기 트랜잭션을 연다.
    public Home getHome() {
        Long userId = userResolver.requireUserId(); // 사용자 확인은 카드 밖에서 - 실패하면 전체가 오류다
        LocalDate today = DateTimeUtils.today();
        CardLoader loader = new CardLoader();

        var attendance = loader.load("attendance", attendanceService::today);
        var leave = loader.load("leave", () -> leaveService.getBalance(today.getYear()));
        List<HomeApproval> approvals = loader.load("approvals", () -> waitingApprovals(today));
        List<HomeSchedule> schedules = loader.load("schedules",
                () -> mapper.selectTodaySchedules(userId, today).stream().map(this::toSchedule).toList());
        NoticePortalPageResponse notices = loader.load("notices", this::visibleNotices);
        List<PortalMessageResponse> unread = loader.load("notifications", () -> messageService.list(null, true));
        var favorites = loader.load("favorites", favoriteService::list);
        FrequentMenus frequent = loader.load("frequentMenus", () -> getFrequentMenus(DEFAULT_MENU_CODES.size()));
        var preferences = loader.load("preferences", preferenceService::get);

        return new Home(DateTimeUtils.now(), greetingItems(approvals, schedules), attendance, leave,
                approvals == null ? null : (long) approvals.size(), first(approvals, APPROVAL_COUNT), schedules,
                notices == null ? null : first(notices.pinned().stream().map(this::toNotice).toList(), NEWS_COUNT),
                notices == null ? null : notices.content().stream().map(this::toNotice).toList(),
                unread == null ? null : (long) unread.size(), first(unread, NOTIFICATION_COUNT), favorites, frequent,
                preferences, loader.cards());
    }

    /**
     * 메소드명 : getFrequentMenus
     * 하는 일  : 기본 자주 찾는 업무 중 내가 볼 수 있는 메뉴만 돌려준다.
     * @param size 최대 개수
     * <pre>[사용처] getHome, PortalHomeController.frequentMenus</pre>
     */
    // TODO:[개선안] 메뉴 방문 기록이 아직 없어 기본 목록만 준다. 방문 기록을 저장하면 최근 30일 상위로 바꾼다.
    public FrequentMenus getFrequentMenus(int size) {
        Map<String, AuthMenuItem> permitted = authService.currentProfile(userResolver.loginId()).menuItems().stream()
                .collect(Collectors.toMap(AuthMenuItem::code, Function.identity(), (first, second) -> first));
        List<FrequentMenu> items = DEFAULT_MENU_CODES.stream().map(permitted::get).filter(item -> item != null)
                .limit(size)
                .map(item -> new FrequentMenu(item.menuId(), item.code(), item.name(), item.path()))
                .toList();
        return new FrequentMenus(BASIS_DEFAULT, items);
    }

    /** 내 차례인 결재 문서: 긴급 → 오래 지난 순. 건수와 목록이 같은 조회를 쓴다. */
    private List<HomeApproval> waitingApprovals(LocalDate today) {
        List<WaitingApprovalResponse> waiting = approvalService.getWaiting();
        if (waiting.isEmpty()) {
            return List.of();
        }
        LocalDate oldest = waiting.stream().map(item -> item.approval().createdAt()).min(Comparator.naturalOrder()).orElse(today);
        Set<LocalDate> holidays = leaveService.holidays(oldest, today);
        return waiting.stream()
                .map(item -> new HomeApproval(item.approval().id(), item.approval().title(), item.approval().urgent(),
                        item.approval().drafterName(), item.approval().createdAt(),
                        businessDaysSince(item.approval().createdAt(), today, holidays), item.proxy()))
                .sorted(Comparator.comparing(HomeApproval::urgent).reversed()
                        .thenComparing(Comparator.comparingInt(HomeApproval::businessDays).reversed()))
                .toList();
    }

    /** 상신 다음 날부터 오늘까지의 평일(휴일 제외) 수. 상신 당일은 0. */
    static int businessDaysSince(LocalDate created, LocalDate today, Set<LocalDate> holidays) {
        int days = 0;
        for (LocalDate date = created.plusDays(1); !date.isAfter(today); date = date.plusDays(1)) {
            boolean weekend = date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
            if (!weekend && !holidays.contains(date)) {
                days++;
            }
        }
        return days;
    }

    /** 공지 화면과 같은 조회(게시 기간·공개 대상 적용). pinned=중요 공지, content=새소식. */
    private NoticePortalPageResponse visibleNotices() {
        NoticePortalSearchRequest condition = new NoticePortalSearchRequest();
        condition.setSeparatePinned(true);
        condition.setSize(NEWS_COUNT);
        return noticeService.list(condition);
    }

    private HomeNotice toNotice(NoticePortalResponse notice) {
        return new HomeNotice(notice.noticeId(), notice.category(), notice.title(), YesNo.Y.equals(notice.pinned()),
                YesNo.Y.equals(notice.urgent()), notice.newNotice(), notice.read(), notice.createdAt());
    }

    private HomeSchedule toSchedule(CamelHashMap row) {
        return new HomeSchedule(row.getLong("scheduleId"), row.getString("kind"), row.getString("title"),
                row.getString("scheduleTime"), YesNo.Y.equals(row.getString("doneYn")));
    }

    /** 먼저 할 일(최대 3개): 긴급 결재, 3영업일 지난 결재, 다음 일정. 조회에 실패한 위젯은 건너뛴다. */
    private List<GreetingItem> greetingItems(List<HomeApproval> approvals, List<HomeSchedule> schedules) {
        List<GreetingItem> items = new ArrayList<>();
        if (approvals != null) {
            long urgent = approvals.stream().filter(HomeApproval::urgent).count();
            long delayed = approvals.stream()
                    .filter(item -> !item.urgent() && item.businessDays() >= DELAYED_BUSINESS_DAYS).count();
            if (urgent > 0) {
                items.add(new GreetingItem(GreetingType.URGENT_APPROVAL, "긴급 결재 " + urgent + "건"));
            }
            if (delayed > 0) {
                items.add(new GreetingItem(GreetingType.DELAYED_APPROVAL, "3일 지난 결재 " + delayed + "건"));
            }
        }
        if (schedules != null) {
            String now = LocalTime.from(DateTimeUtils.now()).format(TIME_FORMAT);
            schedules.stream()
                    .filter(item -> !item.done() && item.time() != null && item.time().compareTo(now) >= 0)
                    .findFirst()
                    .ifPresent(item -> items.add(new GreetingItem(GreetingType.SCHEDULE, item.time() + " " + item.title())));
        }
        return items;
    }

    private <T> List<T> first(List<T> rows, int count) {
        return rows == null ? null : rows.stream().limit(count).toList();
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: Controller → getHome → 업무 Service 들(CardLoader) → 화면용 record → Home.
 * TODO:[개선안] 위젯을 순서대로 조회한다. 느려지면 병렬 조회를 검토한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 메서드 참조(attendanceService::today): () -> attendanceService.today() 를 짧게 쓴 것.
 * 2) 서비스 재사용: 결재·공지 규칙을 홈에서 다시 만들지 않아야 권한 조건이 빠지지 않는다.
 * ============================================================================
 */
