package com.ruda.wcp.module.portal.home.controller;

import com.ruda.wcp.module.portal.home.dto.PortalHomeDtos;
import com.ruda.wcp.module.portal.home.service.HomePreferenceService;
import com.ruda.wcp.module.portal.home.service.PortalHomeDashboardService;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.extern.slf4j.Slf4j;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.home.service.PortalHomeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.home.controller.PortalHomeController
 * 프로그램 목적: 포털 홈·업무 대시보드·내 신청 이력·통합검색 조회 REST API(/api/portal) 요청을 PortalHomeService 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 본인 판단·권한 범위는 Service·SQL 이 한다.
 *  - 사용처    : 포털 홈, 업무 대시보드, 내 정보(신청 이력), 공통 헤더 통합검색
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "포털 홈·대시보드·검색(일반사용자)")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal")
@Validated // 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class PortalHomeController {

    private final PortalHomeService portalHomeService;
    private final PortalHomeDashboardService dashboardService;
    private final HomePreferenceService preferenceService;

    /**
     * 메소드명 : home
     * 하는 일  : GET /api/portal/home 요청을 받아 dashboardService.getHome 을 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - PortalHomeDtos.Home
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/home 호출
     * </pre>
     */
    @Operation(summary = "포털 홈(출퇴근·연차·결재·일정·공지·알림·즐겨찾기·자주 찾는 업무)")
    @GetMapping("/home")
    public CommonResponse<PortalHomeDtos.Home> home() {
        log.info("[Controller] PortalHomeController.home request");
        return CommonResponse.ok(dashboardService.getHome());
    }

    /**
     * 메소드명 : frequentMenus
     * 하는 일  : GET /api/portal/home/frequent-menus 요청에 자주 찾는 업무를 돌려준다.
     * @param size 최대 개수(1~5)
     * <pre>[사용처] 일반사용자 홈 "자주 찾는 업무"</pre>
     */
    @Operation(summary = "자주 찾는 업무")
    @GetMapping("/home/frequent-menus")
    public CommonResponse<PortalHomeDtos.FrequentMenus> frequentMenus(
            @RequestParam(defaultValue = "5") @Min(1) @Max(5) int size) {
        return CommonResponse.ok(dashboardService.getFrequentMenus(size));
    }

    /**
     * 메소드명 : savePreferences
     * 하는 일  : PATCH /api/portal/me/preferences 요청으로 본인 홈 화면 설정을 저장한다.
     * @param request 바꿀 설정
     * <pre>[사용처] 홈 [화면 설정], [통화 설정]</pre>
     */
    @Operation(summary = "홈 화면 개인 설정 저장")
    @PatchMapping("/me/preferences")
    public CommonResponse<PortalHomeDtos.HomePreference> savePreferences(
            @Valid @RequestBody PortalHomeDtos.PreferenceRequest request) {
        return CommonResponse.ok(preferenceService.save(request.home()));
    }

    /**
     * 메소드명 : workDashboard
     * 하는 일  : GET /api/portal/work-dashboard 요청을 받아 portalHomeService.getWorkDashboard 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - PortalDtos.WorkDashboard
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/work-dashboard 호출
     * </pre>
     */
    @Operation(summary = "업무 대시보드(결재·휴가·서비스 신청 진행 현황)")
    @GetMapping("/work-dashboard")
    public CommonResponse<PortalDtos.WorkDashboard> workDashboard() {
        log.info("[Controller] PortalHomeController.workDashboard request");
        return CommonResponse.ok(portalHomeService.getWorkDashboard());
    }

    /**
     * 메소드명 : myRequests
     * 하는 일  : GET /api/portal/my-requests 요청을 받아 portalHomeService.listMyRequests 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<PortalDtos.MyRequest>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/my-requests 호출
     * </pre>
     */
    @Operation(summary = "내 신청 이력(결재·휴가·서비스 통합 조회)")
    @GetMapping("/my-requests")
    public CommonResponse<PageResponse<PortalDtos.MyRequest>> myRequests(@Valid @ModelAttribute PortalDtos.MyRequestSearch condition) {
        log.info("[Controller] PortalHomeController.myRequests request");
        return CommonResponse.ok(portalHomeService.listMyRequests(condition));
    }

    /** 현재 결재·휴가·서비스 원천으로 제공할 수 있는 본인 신청 이력. */
    @GetMapping("/me/applications")
    public CommonResponse<PageResponse<PortalDtos.ApplicationRow>> applications(
            @RequestParam(defaultValue = "MINE") String view,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            @RequestParam(name = "biz_type", required = false) String bizType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(name = "if_error_only", defaultValue = "N") String ifErrorOnly,
            @RequestParam(name = "action_required", defaultValue = "N") String actionRequired,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "applied_at,desc") String sort) {
        return CommonResponse.ok(portalHomeService.listApplications(view, year, month, bizType, status,
                keyword, ifErrorOnly, actionRequired, page, size, sort));
    }

    /** 현재 연결된 결재·휴가·서비스 원천의 본인 신청 연도 요약. */
    @GetMapping("/me/applications/summary")
    public CommonResponse<PortalHomeService.ApplicationSummary> applicationSummary(
            @RequestParam(defaultValue = "MINE") String view,
            @RequestParam(required = false) Integer year,
            @RequestParam(name = "biz_type", required = false) String bizType,
            @RequestParam(required = false) String status) {
        return CommonResponse.ok(portalHomeService.summarizeApplications(view, year, bizType, status));
    }

    /**
     * 메소드명 : search
     * 하는 일  : GET /api/portal/search 요청을 받아 portalHomeService.search 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<PortalDtos.SearchResult>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/search 호출
     * </pre>
     */
    @Operation(summary = "통합검색(공지·게시글·FAQ·자료실·내 문서함, 권한 반영)")
    @GetMapping("/search")
    public CommonResponse<PageResponse<PortalDtos.SearchResult>> search(@Valid @ModelAttribute PortalDtos.SearchCondition condition) {
        log.info("[Controller] PortalHomeController.search request");
        return CommonResponse.ok(portalHomeService.search(condition));
    }
}

/* ============================================================================
 * [코드 리뷰] 포털 조회 컨트롤러. 데이터 흐름: 요청 → 검증(@Valid) → PortalHomeService → CommonResponse. 모두 GET(조회 전용).
 *
 * [초보자 핵심 개념 2가지]
 * 1) @ModelAttribute: 쿼리 문자열(?keyword=..&page=1)을 DTO 필드에 채워 넣고 @Valid 로 검증한다.
 * 2) 조회 전용 API: GET 만 두면 상태가 바뀌지 않아 CSRF 토큰이 필요 없고 캐시·재시도에도 안전하다.
 * ============================================================================
 */
