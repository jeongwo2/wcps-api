package com.ruda.wcp.module.portal.home.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.response.PageResponse;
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
