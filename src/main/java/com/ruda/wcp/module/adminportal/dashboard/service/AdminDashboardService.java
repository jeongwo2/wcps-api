package com.ruda.wcp.module.adminportal.dashboard.service;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.adminportal.AdminPortalErrorCode;
import com.ruda.wcp.module.adminportal.dashboard.dto.DashboardDtos;
import com.ruda.wcp.module.adminportal.dashboard.mapper.AdminDashboardMapper;
import com.ruda.wcp.module.auth.mapper.AuthMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.dashboard.service.AdminDashboardService
 * 프로그램 목적: 관리자 포털의 "관리자 홈"(처리 대기·최근 오류), "통계 대시보드"(접속·게시글·결재·근태·알림·휴가 지표),
 *               "사용자별 메뉴 노출 미리보기"를 제공한다.
 *  - 업무 설명: 모두 읽기 전용 집계다. 최근 오류는 요약(주소·오류 코드·추적 ID)만 보여 주고 스택트레이스·요청 값은 담지 않는다.
 *               메뉴 미리보기는 로그인 때 받는 메뉴와 같은 조회(AuthMapper.selectAccessibleMenus)를 재사용해 결과가 항상 일치한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 관리자 홈 요약  2) 기간별 통계(7·14·30일)  3) 특정 사용자의 메뉴 노출 미리보기
 * 코딩 순서 : ① 최고관리자 확인 → ② 기간 계산(서울 시간) → ③ 집계 조회 → ④ 응답 변환
 *  - 책임      : 관리자 대시보드 집계 (SQL 은 AdminDashboardMapper, 메뉴 조회는 auth 모듈의 AuthMapper 재사용)
 *  - 허용 의존 : global, shared.auth, module.auth.mapper(메뉴 조회 재사용), module.adminportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 조회 전용
public class AdminDashboardService {

    private static final int RECENT_ERROR_COUNT = 5;

    private final AdminDashboardMapper mapper;
    private final AuthMapper authMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getHome
     * 하는 일  : 관리자 홈 — 처리 대기(휴가·표준 신청·문의·재처리 가능한 실패 배치), 오늘 로그인 성공 수, 최근 오류 5건.
     * <pre>[사용처] AdminDashboardController.getHome</pre>
     */
    public DashboardDtos.Home getHome() {
        administratorChecker.requireAdministrator();
        LocalDate today = DateTimeUtils.today();
        return new DashboardDtos.Home(DashboardDtos.Pending.from(mapper.countPending()), mapper.countLoginsOn(today, today.plusDays(1)),
                mapper.selectRecentErrors(RECENT_ERROR_COUNT).stream().map(DashboardDtos.RecentError::from).toList());
    }

    /**
     * 메소드명 : getStatistics
     * 하는 일  : 오늘을 포함한 최근 days 일의 접속(일별 성공·실패)·게시글(일별)·결재·근태·알림·휴가(상태별) 지표를 반환한다.
     * @param days 집계 일수(1~90)
     * <pre>[사용처] AdminDashboardController.getStatistics</pre>
     */
    public DashboardDtos.Statistics getStatistics(int days) {
        administratorChecker.requireAdministrator();
        LocalDate to = DateTimeUtils.today();
        LocalDate from = to.minusDays(days - 1L);
        LocalDate toExclusive = to.plusDays(1);
        return new DashboardDtos.Statistics(from, to,
                mapper.selectLoginDaily(from, toExclusive).stream()
                        .map(row -> new DashboardDtos.LoginDay(row.getLocalDate("statDate"), row.getInt("successCount", 0), row.getInt("failCount", 0))).toList(),
                mapper.selectPostDaily(from, toExclusive).stream()
                        .map(row -> new DashboardDtos.DayCount(row.getLocalDate("statDate"), row.getInt("totalCount", 0))).toList(),
                keyCounts(mapper.selectApprovalByStatus(from, toExclusive)), keyCounts(mapper.selectAttendanceByStatus(from, toExclusive)),
                keyCounts(mapper.selectNotificationByStatus(from, toExclusive)), keyCounts(mapper.selectLeaveByStatus(from, toExclusive)));
    }

    /**
     * 메소드명 : previewMenus
     * 하는 일  : 지정한 사용자가 로그인하면 보게 될 메뉴(권한 있는 메뉴)를 미리 보여 준다. 사용자별 권한 점검용이다.
     * @throws BusinessException ADP_001 사용 중인 사용자가 아님
     * <pre>[사용처] AdminDashboardController.previewMenus</pre>
     */
    public List<DashboardDtos.MenuItem> previewMenus(Long userId) {
        administratorChecker.requireAdministrator();
        String loginId = mapper.findLoginIdByUserId(userId);
        if (loginId == null) {
            throw new BusinessException(AdminPortalErrorCode.USER_NOT_FOUND);
        }
        return authMapper.selectAccessibleMenus(loginId).stream()
                .map(menu -> new DashboardDtos.MenuItem(menu.getLong("menuId"), menu.getLong("parentMenuId"), menu.getString("menuCode"),
                        menu.getString("menuNm"), menu.getString("menuTypeCode"), menu.getString("menuUrl"), menu.getInteger("sortOrdr"))).toList();
    }

    /**
     * 메소드명 : keyCounts
     * 하는 일  : 통계 조회 행(statKey, 건수)을 키별 건수 응답 목록으로 변환한다.
     * @param rows 통계 조회 행 목록
     * @return 키별 건수 목록
     * <pre>
     *  [사용처] 관리자 대시보드 집계 메서드
     * </pre>
     */
    private List<DashboardDtos.KeyCount> keyCounts(List<CamelHashMap> rows) {
        Function<CamelHashMap, DashboardDtos.KeyCount> convert = row -> new DashboardDtos.KeyCount(row.getString("statKey"), row.getInt("totalCount", 0));
        return rows.stream().map(convert).toList();
    }
}

/* ============================================================================
 * [코드 리뷰] 관리자 대시보드 서비스. 데이터 흐름: Controller → 최고관리자 확인 → 기간 계산 → 읽기 전용 집계 → 응답.
 * - 보안 관련: 서버 인가, 오류 로그는 요약만 노출(스택트레이스·요청 값 제외) → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 통계는 매 요청마다 원본 테이블을 집계한다. 데이터가 커지면 일 단위 집계 테이블(배치)로 바꾼다. "자주 쓰는 관리 메뉴"는 사용자별 즐겨찾기 저장이 필요하다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 기간 비교(포함~미포함): 날짜 시각 컬럼은 "시작일 이상, 종료일 다음날 미만"으로 비교해야 종료일 하루가 통째로 포함된다.
 * 2) 재사용의 이점: 로그인 때 쓰는 메뉴 조회를 그대로 불러 쓰면 "미리보기"와 "실제 로그인 결과"가 어긋날 수 없다.
 * ============================================================================
 */
