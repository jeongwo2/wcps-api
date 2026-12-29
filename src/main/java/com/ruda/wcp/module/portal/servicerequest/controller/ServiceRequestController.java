package com.ruda.wcp.module.portal.servicerequest.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.servicerequest.service.ServiceRequestService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.servicerequest.controller.ServiceRequestController
 * 프로그램 목적: 서비스 신청·내 신청 현황·취소·관리자 처리 REST API(/api/portal/service-requests) 요청을 ServiceRequestService 로 전달한다.
 *  - 사용처    : 서비스 신청 화면 (메뉴 MYW_SVC_REQ)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "서비스 신청(일반사용자)")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal/service-requests")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class ServiceRequestController {

    private static final String STATUS_PATTERN = "REQUESTED|IN_PROGRESS|COMPLETED|REJECTED|CANCELED";

    private final ServiceRequestService serviceRequestService;

    /**
     * 메소드명 : create
     * 하는 일  : POST /api/portal/service-requests 요청을 받아 serviceRequestService.create 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - PortalDtos.ServiceRequest
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/portal/service-requests 호출
     * </pre>
     */
    @Operation(summary = "서비스 신청(IT·총무·인사·기타)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<PortalDtos.ServiceRequest> create(@Valid @RequestBody PortalDtos.ServiceRequestSaveRequest request) {
        log.info("[Controller] ServiceRequestController.create request");
        return CommonResponse.ok(serviceRequestService.create(request));
    }

    /**
     * 메소드명 : listMine
     * 하는 일  : GET /api/portal/service-requests 요청을 받아 serviceRequestService.listMine 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param status 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<PortalDtos.ServiceRequest>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/service-requests 호출
     * </pre>
     */
    @Operation(summary = "내 서비스 신청 현황")
    @GetMapping
    public CommonResponse<List<PortalDtos.ServiceRequest>> listMine(
            @RequestParam(required = false) @Pattern(regexp = STATUS_PATTERN) String status) {
        log.info("[Controller] ServiceRequestController.listMine request");
        return CommonResponse.ok(serviceRequestService.listMine(status));
    }

    /** 본인 서비스 신청 상세. */
    @GetMapping("/{svcReqId}")
    public CommonResponse<PortalDtos.ServiceRequest> detailMine(@PathVariable @Positive Long svcReqId) {
        return CommonResponse.ok(serviceRequestService.detailMine(svcReqId));
    }

    /**
     * 메소드명 : cancel
     * 하는 일  : PATCH /api/portal/service-requests/{svcReqId}/cancel 요청을 받아 serviceRequestService.cancel 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param svcReqId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/portal/service-requests/{svcReqId}/cancel 호출
     * </pre>
     */
    @Operation(summary = "내 신청 취소(접수 상태만)")
    @PatchMapping("/{svcReqId}/cancel")
    public CommonResponse<Void> cancel(@PathVariable @Positive Long svcReqId) {
        log.info("[Controller] ServiceRequestController.cancel request");
        serviceRequestService.cancel(svcReqId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : listOpen
     * 하는 일  : GET /api/portal/service-requests/open 요청을 받아 serviceRequestService.listOpen 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param status 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<PortalDtos.ServiceRequest>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/service-requests/open 호출
     * </pre>
     */
    @Operation(summary = "처리 대상 신청 목록(관리자, 기본 접수·처리중)")
    @GetMapping("/open")
    public CommonResponse<List<PortalDtos.ServiceRequest>> listOpen(
            @RequestParam(required = false) @Pattern(regexp = STATUS_PATTERN) String status) {
        log.info("[Controller] ServiceRequestController.listOpen request");
        return CommonResponse.ok(serviceRequestService.listOpen(status));
    }

    /**
     * 메소드명 : decide
     * 하는 일  : PATCH /api/portal/service-requests/{svcReqId}/decision 요청을 받아 serviceRequestService.decide 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param svcReqId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - PortalDtos.ServiceRequest
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/portal/service-requests/{svcReqId}/decision 호출
     * </pre>
     */
    @Operation(summary = "신청 처리(관리자): 처리중·완료·반려. 반려는 사유 필수")
    @PatchMapping("/{svcReqId}/decision")
    public CommonResponse<PortalDtos.ServiceRequest> decide(@PathVariable @Positive Long svcReqId,
            @Valid @RequestBody PortalDtos.ServiceDecisionRequest request) {
        log.info("[Controller] ServiceRequestController.decide request");
        return CommonResponse.ok(serviceRequestService.decide(svcReqId, request));
    }
}

/* ============================================================================
 * [코드 리뷰] 서비스 신청 컨트롤러. 데이터 흐름: 요청 → 검증 → ServiceRequestService → CommonResponse. /open·/decision 은 Service 가 관리자만 허용한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 요청 DTO 에 신청자·상태 필드가 없다: 클라이언트가 보낼 수 있는 값(유형·제목·내용)만 선언해 위조를 막는다.
 * 2) 고정 경로 우선: "/open" 처럼 고정 경로는 "/{id}" 보다 먼저 매칭되므로 같은 이름의 ID 와 충돌하지 않는다.
 * ============================================================================
 */
