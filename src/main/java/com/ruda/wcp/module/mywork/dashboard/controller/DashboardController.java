package com.ruda.wcp.module.mywork.dashboard.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.mywork.dashboard.dto.response.AdminDashboardResponse;
import com.ruda.wcp.module.mywork.dashboard.dto.response.DeveloperDashboardResponse;
import com.ruda.wcp.module.mywork.dashboard.service.DashboardService;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.dashboard.controller.DashboardController
 * 프로그램 목적: 역할별 실시간 대시보드 읽기 API를 표준 응답으로 제공한다.
 * 주요 기능 : 관리자·개발자 GET / 코딩 순서 : 요청 → Service → CommonResponse
 * 변경이력 : 2026.11.18 WCPS 최초작성
 * ============================================================================
 */
@Slf4j
@RestController // JSON 응답
@RequestMapping("/api/dashboard") // context-path /wcps 하위
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService service;

    /**
     * 메소드명 : admin
     * 하는 일 : 최고관리자 계정 집계를 반환한다.
     * @return 표준 관리자 집계 응답
     * <pre>[사용처] 관리자 대시보드</pre>
     */
    @GetMapping("/admin") // 읽기 전용
    public CommonResponse<AdminDashboardResponse> admin() {
        log.info("[Controller] DashboardController.admin request");
        return CommonResponse.ok(service.getAdminSummary());
    }

    /**
     * 메소드명 : developer
     * 하는 일 : 개발자 운영 집계를 반환한다.
     * @return 표준 개발자 집계 응답
     * <pre>[사용처] 개발자 대시보드</pre>
     */
    @GetMapping("/developer") // 읽기 전용
    public CommonResponse<DeveloperDashboardResponse> developer() {
        log.info("[Controller] DashboardController.developer request");
        return CommonResponse.ok(service.getDeveloperSummary());
    }
}
/* 코드 리뷰: 인가는 Service가 수행한다. 핵심 개념: Controller는 HTTP 경계, CommonResponse는 공통 성공·오류 계약이다. */

/* ============================================================================
 * [코드 리뷰] 대시보드 컨트롤러(/api/dashboard). 관리자·개발자 요약 집계를 제공한다.
 * - 사용처: 대시보드 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
