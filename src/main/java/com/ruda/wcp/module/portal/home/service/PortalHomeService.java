package com.ruda.wcp.module.portal.home.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.portal.PortalConstants;
import com.ruda.wcp.module.portal.PortalUserResolver;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.favorite.service.FavoriteService;
import com.ruda.wcp.module.portal.home.mapper.PortalMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.home.service.PortalHomeService
 * 프로그램 목적: 포털 홈(중요 공지·결재 대기·오늘 일정·알림·즐겨찾기), 업무 대시보드(진행 현황), 내 신청 이력(결재·휴가·서비스 통합), 통합검색을 조회한다.
 *  - 업무 설명: 모두 조회 전용이다. 개인 데이터는 본인 조건으로, 홈 공지는 게시 상태 조건으로 읽는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 포털 홈  2) 업무 대시보드  3) 내 신청 이력  4) 통합검색
 * 코딩 순서 : ① 로그인 사용자 → ② 영역별 조회 → ③ 응답 DTO 조립
 *  - 책임      : 화면별 집계 조립 (SQL 은 PortalMapper)
 *  - 변경 영향 : /api/portal/home, /work-dashboard, /my-requests, /search
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 포털 홈·대시보드·이력·검색 조회 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 조회 전용
public class PortalHomeService {

    private final PortalMapper mapper;
    private final PortalUserResolver userResolver;
    private final FavoriteService favoriteService;

    /**
     * 메소드명 : getHome
     * 하는 일  : 포털 홈에 필요한 공지·결재 대기·오늘 일정·미확인 알림 수·즐겨찾기를 한 번에 반환한다.
     * <pre>[사용처] PortalHomeController.home</pre>
     */
    public PortalDtos.Home getHome() {
        Long userId = userResolver.requireUserId();
        int size = PortalConstants.HOME_LIST_SIZE;
        List<PortalDtos.HomeNotice> notices = mapper.selectPinnedNotices(size).stream()
                .map(PortalDtos.HomeNotice::from).toList();
        long waitingApprovalCount = mapper.countWaitingApprovals(userId);
        List<PortalDtos.HomeApproval> waitingApprovals = mapper.selectWaitingApprovals(userId, size).stream()
                .map(PortalDtos.HomeApproval::from).toList();
        List<PortalDtos.HomeSchedule> todaySchedules = mapper.selectTodaySchedules(userId, DateTimeUtils.today()).stream()
                .map(PortalDtos.HomeSchedule::from).toList();
        long unreadNotificationCount = mapper.countUnreadNotifications(userId);
        return new PortalDtos.Home(notices, waitingApprovalCount, waitingApprovals, todaySchedules,
                unreadNotificationCount, favoriteService.list());
    }

    /**
     * 메소드명 : getWorkDashboard
     * 하는 일  : 내 결재·휴가·서비스 신청의 상태별 건수와 결재 대기 건수를 반환한다.
     * <pre>[사용처] PortalHomeController.workDashboard</pre>
     */
    public PortalDtos.WorkDashboard getWorkDashboard() {
        Long userId = userResolver.requireUserId();
        return new PortalDtos.WorkDashboard(mapper.countWaitingApprovals(userId),
                toCounts(mapper.countApprovalsByStatus(userId)), toCounts(mapper.countLeavesByStatus(userId)),
                toCounts(mapper.countServicesByStatus(userId)));
    }

    /**
     * 메소드명 : listMyRequests
     * 하는 일  : 결재 기안·휴가 신청·서비스 신청을 합쳐 최근 신청순으로 반환한다(종류·상태 필터, 페이징).
     * <pre>[사용처] PortalHomeController.myRequests</pre>
     */
    public PageResponse<PortalDtos.MyRequest> listMyRequests(PortalDtos.MyRequestSearch condition) {
        Long userId = userResolver.requireUserId();
        String kind = StringUtils.trimToNull(condition.getKind());
        String status = StringUtils.trimToNull(condition.getStatus());
        long total = mapper.countMyRequests(userId, kind, status);
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<PortalDtos.MyRequest> rows = mapper.selectMyRequests(userId, kind, status, condition.getSize(), condition.getOffset())
                .stream().map(PortalDtos.MyRequest::from).toList();
        return PageResponse.of(rows, total, condition);
    }

    /** 현행 결재·휴가·서비스 원천의 본인 신청 이력을 설계 경로에서 조회한다. */
    public PageResponse<PortalDtos.ApplicationRow> listApplications(String view, Integer year, Integer month,
            String bizType, String status, String keyword, String ifErrorOnly, String actionRequired,
            int page, int size, String sort) {
        if (!"MINE".equals(view) || page < 1 || page > PageCondition.MAX_PAGE
                || size < 1 || size > PageCondition.MAX_SIZE
                || (year != null && (year < 2000 || year > 2100))
                || (month != null && (month < 1 || month > 12))
                || !"N".equals(ifErrorOnly) || !"N".equals(actionRequired)
                || (!"applied_at,desc".equals(sort) && !"applied_at,asc".equals(sort))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        String statusValue = StringUtils.trimToNull(status);
        String search = StringUtils.trimToNull(keyword);
        if ((statusValue != null && !statusValue.matches("[A-Z_]{1,20}"))
                || (search != null && search.length() > 100)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<String> selected = parseApplicationKinds(bizType);
        int selectedYear = year == null ? DateTimeUtils.today().getYear() : year;
        LocalDateTime fromAt = YearMonth.of(selectedYear, month == null ? 1 : month).atDay(1).atStartOfDay();
        LocalDateTime toAt = month == null ? fromAt.plusYears(1) : fromAt.plusMonths(1);
        PageCondition paging = new PageCondition();
        paging.setPage(page);
        paging.setSize(size);
        Long userId = userResolver.requireUserId();
        long total = mapper.countApplications(userId, selected, statusValue, search, fromAt, toAt);
        return PageResponse.ofLoaded(total, paging, () -> mapper.selectApplications(userId, selected, statusValue,
                search, fromAt, toAt, sort, size, paging.getOffset()).stream()
                .map(PortalDtos.ApplicationRow::from).toList());
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ApplicationSummary(int year, String view, Map<String, Long> counts,
            Map<String, Long> byBizType, long matchedCnt, String coverage) { }

    /** 목록과 동일한 본인 원천을 연도별로 집계한다. 미지원 원천은 포함하지 않는다. */
    public ApplicationSummary summarizeApplications(String view, Integer year, String bizType, String status) {
        if (!"MINE".equals(view) || (year != null && (year < 2000 || year > 2100))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        String statusValue = StringUtils.trimToNull(status);
        if (statusValue != null && !statusValue.matches("[A-Z_]{1,20}")) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<String> kinds = parseApplicationKinds(bizType);
        int selectedYear = year == null ? DateTimeUtils.today().getYear() : year;
        LocalDateTime fromAt = YearMonth.of(selectedYear, 1).atDay(1).atStartOfDay();
        Map<String, Long> counts = new LinkedHashMap<>();
        for (String key : List.of("ALL", "DRAFT", "IN_PROGRESS", "DONE", "REJECTED", "CANCELED", "OTHER")) {
            counts.put(key, 0L);
        }
        Map<String, Long> byBizType = new LinkedHashMap<>();
        for (String key : List.of("APPR", "LEAVE", "SVC")) {
            byBizType.put(key, 0L);
        }
        List<CamelHashMap> rows = mapper.selectApplicationSummaryCounts(userResolver.requireUserId(), kinds,
                statusValue, null, fromAt, fromAt.plusYears(1));
        for (CamelHashMap row : rows) {
            long count = row.getLong("cnt", 0L);
            String kind = switch (row.getString("kind")) {
                case "APPROVAL" -> "APPR";
                case "SERVICE" -> "SVC";
                case "LEAVE" -> "LEAVE";
                default -> throw new IllegalStateException("Unexpected application kind");
            };
            counts.merge("ALL", count, Long::sum);
            counts.merge(normalizeApplicationStatus(row.getString("statusCode")), count, Long::sum);
            byBizType.merge(kind, count, Long::sum);
        }
        return new ApplicationSummary(selectedYear, view, Map.copyOf(counts), Map.copyOf(byBizType),
                counts.get("ALL"), "APPR_LEAVE_SVC_ONLY");
    }

    private List<String> parseApplicationKinds(String bizType) {
        Set<String> kinds = new LinkedHashSet<>();
        if (StringUtils.isNotBlank(bizType)) {
            for (String value : bizType.split(",", -1)) {
                switch (value.trim()) {
                    case "APPR" -> kinds.add("APPROVAL");
                    case "LEAVE" -> kinds.add("LEAVE");
                    case "SVC" -> kinds.add("SERVICE");
                    default -> throw new BusinessException(CommonErrorCode.INVALID_INPUT);
                }
            }
        }
        return List.copyOf(kinds);
    }

    private String normalizeApplicationStatus(String status) {
        if (status == null) return "OTHER";
        return switch (status) {
            case "DRAFT" -> "DRAFT";
            case "PROGRESS", "SUBMITTED", "REQUESTED", "APPR_WAIT", "ASSIGNED", "IN_PROGRESS", "SUPPLEMENT" -> "IN_PROGRESS";
            case "APPROVED", "COMPLETED", "DONE" -> "DONE";
            case "REJECTED" -> "REJECTED";
            case "CANCELED", "WITHDRAWN" -> "CANCELED";
            default -> "OTHER";
        };
    }

    /**
     * 메소드명 : search
     * 하는 일  : 공지·게시글·FAQ·자료실·내 문서함을 키워드(+유형·기간)로 검색한다. 내 문서함은 내 문서와 나에게 공유된 문서만 나온다.
     * <pre>[사용처] PortalHomeController.search</pre>
     */
    public PageResponse<PortalDtos.SearchResult> search(PortalDtos.SearchCondition condition) {
        Long userId = userResolver.requireUserId();
        LocalDate today = DateTimeUtils.today();
        String keyword = condition.getKeyword().trim();
        String type = StringUtils.trimToNull(condition.getType());
        // 종료일은 다음 날 0시 미만으로 비교하므로 그날의 모든 시각이 검색 범위에 포함된다.
        LocalDateTime fromAt = condition.getFrom() == null ? null : DateTimeUtils.startOfDay(condition.getFrom());
        LocalDateTime toAt = condition.getTo() == null ? null : DateTimeUtils.startOfNextDay(condition.getTo());
        long total = mapper.countSearch(userId, today, keyword, type, fromAt, toAt);
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<PortalDtos.SearchResult> rows = mapper
                .selectSearch(userId, today, keyword, type, fromAt, toAt, condition.getSize(), condition.getOffset())
                .stream().map(PortalDtos.SearchResult::from).toList();
        return PageResponse.of(rows, total, condition);
    }

    /** 상태별 건수 행(status_code, cnt)을 {상태=건수} 맵으로 바꾼다. */
    private Map<String, Long> toCounts(List<CamelHashMap> rows) {
        Map<String, Long> counts = new HashMap<>();
        for (CamelHashMap row : rows) {
            counts.put(row.getString("statusCode"), row.getLong("cnt", 0L));
        }
        return counts;
    }
}

/* ============================================================================
 * [코드 리뷰] 포털 홈 서비스. 데이터 흐름: 로그인 사용자 → 영역별 본인 조건 조회 → DTO 조립. 쓰기 없음.
 * - 통합검색은 키워드 2자 이상·유형·기간 필터를 쓰고, 문서함은 본인·공유 범위로 제한해 권한이 반영된 결과만 낸다.
 * - 개선점: 홈의 영역별 조회가 순차 실행이다. 느려지면 영역별 캐시나 분리 API 를 검토한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 집계 API: 화면이 여러 번 호출하지 않도록 홈에 필요한 데이터를 서버가 한 번에 모아 준다.
 * 2) UNION ALL: 모양이 다른 테이블(결재·휴가·서비스)의 컬럼을 같은 모양으로 맞춰 하나의 목록처럼 정렬·페이징한다.
 * ============================================================================
 */
