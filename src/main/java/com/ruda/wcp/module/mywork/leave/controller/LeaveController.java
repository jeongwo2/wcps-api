package com.ruda.wcp.module.mywork.leave.controller;

import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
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
import com.ruda.wcp.module.mywork.leave.dto.request.LeaveCreateRequest;
import com.ruda.wcp.module.mywork.leave.dto.request.LeaveDecisionRequest;
import com.ruda.wcp.module.mywork.leave.dto.response.LeaveBalanceResponse;
import com.ruda.wcp.module.mywork.leave.dto.response.LeaveCalcResponse;
import com.ruda.wcp.module.mywork.leave.dto.response.LeaveRequestResponse;
import com.ruda.wcp.module.mywork.leave.service.LeaveService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.mywork.leave.controller.LeaveController
 * 프로그램 목적: 휴가 신청·잔여일·신청 현황·취소·관리자 처리 REST API(/api/portal/leaves) 요청을 LeaveService 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 본인 판단·잔여 계산·관리자 인가는 Service 가 한다.
 *  - 사용처    : 휴가 신청, 휴가 신청 현황 화면 (메뉴 MYW_LEAVE)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "휴가 관리(일반사용자)")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal/leaves")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class LeaveController {

    private final LeaveService leaveService;

    /**
     * 메소드명 : balance
     * 하는 일  : GET /api/portal/leaves/balance 요청을 받아 leaveService.getBalance 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param year 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - LeaveBalanceResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/leaves/balance 호출
     * </pre>
     */
    @Operation(summary = "내 연차 현황(부여·사용·승인 대기·잔여)")
    @GetMapping("/balance")
    public CommonResponse<LeaveBalanceResponse> balance(@RequestParam @Min(2000) @Max(2100) int year) {
        log.info("[Controller] LeaveController.balance request");
        return CommonResponse.ok(leaveService.getBalance(year));
    }

    /**
     * 메소드명 : calc
     * 하는 일  : GET /api/portal/leaves/calc 요청을 받아 leaveService.calc 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param type 휴가 유형(ANNUAL, HALF_AM, HALF_PM)
     * @param startDate 시작일
     * @param endDate 종료일
     * @return 공통 응답(CommonResponse) - LeaveCalcResponse
     * <pre>
     *  [사용처] 휴가 신청 화면에서 기간·유형 선택 시 GET /api/portal/leaves/calc 호출
     * </pre>
     */
    @Operation(summary = "휴가 일수 미리보기(차감 일수·신청 후 잔여·중복 여부). 저장하지 않음")
    @GetMapping("/calc")
    public CommonResponse<LeaveCalcResponse> calc(@RequestParam @Pattern(regexp = "ANNUAL|HALF_AM|HALF_PM") String type,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        log.info("[Controller] LeaveController.calc request");
        return CommonResponse.ok(leaveService.calc(type, startDate, endDate));
    }

    /**
     * 메소드명 : listMine
     * 하는 일  : GET /api/portal/leaves 요청을 받아 leaveService.listMine 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param year 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<LeaveRequestResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/leaves 호출
     * </pre>
     */
    @Operation(summary = "내 휴가 신청 현황(시작일 기준 연도)")
    @GetMapping
    public CommonResponse<List<LeaveRequestResponse>> listMine(@RequestParam @Min(2000) @Max(2100) int year) {
        log.info("[Controller] LeaveController.listMine request");
        return CommonResponse.ok(leaveService.listMine(year));
    }

    /** 본인 휴가 신청 상세. */
    @GetMapping("/{leaveReqId}")
    public CommonResponse<LeaveRequestResponse> detailMine(@PathVariable @Positive Long leaveReqId) {
        return CommonResponse.ok(leaveService.detailMine(leaveReqId));
    }

    /**
     * 메소드명 : create
     * 하는 일  : POST /api/portal/leaves 요청을 받아 leaveService.create 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - LeaveRequestResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/portal/leaves 호출
     * </pre>
     */
    @Operation(summary = "휴가 신청(연차·반차). 일수는 서버가 계산")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<LeaveRequestResponse> create(@Valid @RequestBody LeaveCreateRequest request) {
        log.info("[Controller] LeaveController.create request");
        return CommonResponse.ok(leaveService.create(request));
    }

    /**
     * 메소드명 : cancel
     * 하는 일  : PATCH /api/portal/leaves/{leaveReqId}/cancel 요청을 받아 leaveService.cancel 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param leaveReqId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/portal/leaves/{leaveReqId}/cancel 호출
     * </pre>
     */
    @Operation(summary = "내 신청 취소(처리 전 또는 시작 전 승인 건)")
    @PatchMapping("/{leaveReqId}/cancel")
    public CommonResponse<Void> cancel(@PathVariable @Positive Long leaveReqId) {
        log.info("[Controller] LeaveController.cancel request");
        leaveService.cancel(leaveReqId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : pending
     * 하는 일  : GET /api/portal/leaves/pending 요청을 받아 leaveService.listPending 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - List<LeaveRequestResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/leaves/pending 호출
     * </pre>
     */
    @Operation(summary = "처리 대기 신청 목록(관리자)")
    @GetMapping("/pending")
    public CommonResponse<List<LeaveRequestResponse>> pending() {
        log.info("[Controller] LeaveController.pending request");
        return CommonResponse.ok(leaveService.listPending());
    }

    /**
     * 메소드명 : decide
     * 하는 일  : PATCH /api/portal/leaves/{leaveReqId}/decision 요청을 받아 leaveService.decide 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param leaveReqId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/portal/leaves/{leaveReqId}/decision 호출
     * </pre>
     */
    @Operation(summary = "신청 승인·반려(관리자). 반려는 사유 필수")
    @PatchMapping("/{leaveReqId}/decision")
    public CommonResponse<Void> decide(@PathVariable @Positive Long leaveReqId,
            @Valid @RequestBody LeaveDecisionRequest request) {
        log.info("[Controller] LeaveController.decide request");
        leaveService.decide(leaveReqId, request);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 휴가 컨트롤러. 데이터 흐름: 요청 → 검증 → LeaveService → CommonResponse. /pending·/decision 은 서비스에서 관리자만 허용한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 요청 DTO(record): 신청자·일수·상태를 받는 필드가 없다. 클라이언트가 보낼 수 있는 값만 선언해 위조를 막는다.
 * 2) PATCH: 자원 일부(상태)만 바꾸는 요청. 취소·처리는 상태만 바꾸므로 PUT 이 아니라 PATCH 를 쓴다.
 * ============================================================================
 */
