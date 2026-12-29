package com.ruda.wcp.module.mywork.dashboard.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.auth.mapper.AuthMapper;
import com.ruda.wcp.module.mywork.dashboard.dto.response.AdminDashboardResponse;
import com.ruda.wcp.module.mywork.dashboard.dto.response.DeveloperDashboardResponse;
import com.ruda.wcp.module.mywork.dashboard.mapper.DashboardMapper;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.code.PlatformCodes;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.dashboard.service.DashboardService
 * 프로그램 목적: 메뉴 표시와 독립적으로 현재 유효 역할을 확인한 뒤 실시간 집계를 제공한다.
 * 주요 기능 : 역할별 서버 인가·한국 오늘 범위·읽기 집계 / 코딩 순서 : 인증 → 역할 → 기간 → DTO
 * 변경이력 : 2026.11.18 WCPS 최초작성 (대시보드 전용 보안 경계 승인)
 * ============================================================================
 */
@Service // 대시보드 업무 Bean
@RequiredArgsConstructor
@Transactional(readOnly = true) // 인가와 집계를 읽기 전용 트랜잭션에서 실행
public class DashboardService {

    private static final String DEVELOPER_ROLE = "DEVELOPER";

    private final CurrentUserProvider currentUserProvider;
    private final AuthMapper authMapper;
    private final DashboardMapper dashboardMapper;

    /**
     * 메소드명 : getAdminSummary
     * 하는 일 : [2 단계] SYS_ADMIN만 전체 계정 집계를 조회한다.
     * @return 관리자 집계
     * @throws BusinessException 미인증 401, 유효 SYS_ADMIN 없음 403
     * <pre>[사용처] DashboardController.admin</pre>
     */
    public AdminDashboardResponse getAdminSummary() {
        requireDashboardRole(false);
        // 날짜를 한 번만 구해 자정을 걸치는 요청에도 일관된 반개방 구간을 사용한다.
        LocalDate today = DateTimeUtils.today();
        return AdminDashboardResponse.from(dashboardMapper.selectAdminSummary(
                DateTimeUtils.startOfDay(today), DateTimeUtils.startOfNextDay(today)));
    }

    /**
     * 메소드명 : getDeveloperSummary
     * 하는 일 : [2 단계] DEVELOPER 또는 SYS_ADMIN만 운영 집계를 조회한다.
     * @return 개발자 집계
     * @throws BusinessException 미인증 401, 유효 역할 없음 403
     * <pre>[사용처] DashboardController.developer</pre>
     */
    public DeveloperDashboardResponse getDeveloperSummary() {
        requireDashboardRole(true);
        LocalDate today = DateTimeUtils.today();
        return DeveloperDashboardResponse.from(dashboardMapper.selectDeveloperSummary(
                DateTimeUtils.startOfDay(today), DateTimeUtils.startOfNextDay(today)));
    }

    /**
     * 메소드명 : requireDashboardRole
     * 하는 일 : 세션 역할이나 메뉴 권한 대신 DB의 활성 WCP 역할·할당 유효기간을 재검증한다.
     * @param allowDeveloper 개발자 역할 허용 여부
     * @throws BusinessException 미인증 401, 권한 없음 403
     * <pre>[사용처] 이 Service의 역할별 집계 메서드</pre>
     */
    private void requireDashboardRole(boolean allowDeveloper) {
        String loginId = currentUserProvider.getLoginId();
        List<String> roles = authMapper.selectActiveRoleCodes(loginId);
        // [주의] 공통 관리자 인가 로직은 변경하지 않는다. 이 API는 기존 AuthMapper의 유효기간 정책을 따른다.
        if (!roles.contains(PlatformCodes.ADMIN_AUTHOR_GRP_CODE) && !(allowDeveloper && roles.contains(DEVELOPER_ROLE))) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
    }
}
/* ============================================================================
 * 코드 리뷰: 인증 → 활성 WCP 역할 → 집계 → DTO. 데이터 생성·변경, 메뉴 권한 우회, 개인정보 응답 없음.
 * 핵심 개념 1) 서버 인가는 UI 숨김과 별개다. 2) 반개방 구간은 다음 날 자정을 제외하여 밀리초 경계를 보존한다.
 * ============================================================================
 */

/* ============================================================================
 * [코드 리뷰] 대시보드 집계 서비스. 데이터 흐름: 현재 유효 권한 확인(메뉴 표시와 무관) → 실시간 집계 조회 → 관리자·개발자 요약 응답.
 * - 개발자 요약은 관리자 또는 개발자 역할만 허용한다. 화면 메뉴가 보인다고 접근을 허용하지 않는다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 서버 인가: 메뉴를 숨겨도 API 는 직접 호출할 수 있으므로 서비스에서 역할을 다시 확인한다.
 * 2) 집계 쿼리: 목록이 아니라 건수·합계만 계산해 응답이 작고 개인정보가 노출되지 않는다.
 * ============================================================================
 */
