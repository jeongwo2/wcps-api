package com.ruda.wcp.module.adminportal.dashboard.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.adminportal.dashboard.dto.AdminHomeDtos;
import com.ruda.wcp.module.adminportal.dashboard.dto.DashboardDtos;
import com.ruda.wcp.module.adminportal.dashboard.service.AdminDashboardService;
import com.ruda.wcp.module.adminportal.dashboard.service.AdminHomeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.dashboard.controller.AdminDashboardController
 * 프로그램 목적: 관리자 홈·통계 대시보드·사용자별 메뉴 노출 미리보기 REST API(/api/admin/home, /statistics, /users/{id}/menus) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 최고관리자 인가는 Service 가 판단한다. 모두 읽기 전용(GET)이다.
 *  - 사용처    : 관리자 홈, 통계 대시보드, 메뉴 권한 관리의 사용자별 노출 미리보기
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 홈·통계·메뉴 미리보기")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class AdminDashboardController {

    private final AdminDashboardService service;
    private final AdminHomeService homeService;

    /**
     * 메소드명 : getHome
     * 하는 일  : GET /api/admin/home 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - DashboardDtos.Home
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/home 호출
     * </pre>
     */
    @Operation(summary = "관리자 홈(KPI·이상 징후·처리 대기·일정·변경 이력·오류)")
    @GetMapping("/home")
    public CommonResponse<AdminHomeDtos.Home> getHome() {
        log.info("[Controller] AdminDashboardController.getHome request");
        return CommonResponse.ok(homeService.getHome());
    }

    /**
     * 메소드명 : getStatistics
     * 하는 일  : GET /api/admin/statistics 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param days 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - DashboardDtos.Statistics
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/statistics 호출
     * </pre>
     */
    @Operation(summary = "통계 대시보드(최근 days 일: 접속·게시글·결재·근태·알림·휴가)")
    @GetMapping("/statistics")
    public CommonResponse<DashboardDtos.Statistics> getStatistics(@RequestParam(defaultValue = "7") @Min(1) @Max(90) int days) {
        log.info("[Controller] AdminDashboardController.getStatistics request");
        return CommonResponse.ok(service.getStatistics(days));
    }

    /**
     * 메소드명 : previewMenus
     * 하는 일  : GET /api/admin/users/{userId}/menus 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param userId 경로 변수
     * @return 공통 응답(CommonResponse) - List<DashboardDtos.MenuItem>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/users/{userId}/menus 호출
     * </pre>
     */
    @Operation(summary = "사용자별 메뉴 노출 미리보기(로그인 시 받는 메뉴와 같은 기준)")
    @GetMapping("/users/{userId}/menus")
    public CommonResponse<List<DashboardDtos.MenuItem>> previewMenus(@PathVariable @Positive Long userId) {
        log.info("[Controller] AdminDashboardController.previewMenus request");
        return CommonResponse.ok(service.previewMenus(userId));
    }
}

/* ============================================================================
 * [코드 리뷰] 관리자 대시보드 컨트롤러. 데이터 흐름: 요청 → 검증 → AdminDashboardService → CommonResponse.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 기본값이 있는 파라미터: days 를 생략하면 7 로 처리하고, @Min·@Max 로 범위를 제한해 과도한 집계를 막는다.
 * 2) 읽기 전용 API: 집계·미리보기는 데이터를 바꾸지 않으므로 GET 만 제공한다.
 * ============================================================================
 */
