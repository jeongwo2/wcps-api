package com.ruda.wcp.module.system.userleave.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.system.userleave.dto.request.LeaveSaveRequest;
import com.ruda.wcp.module.system.userleave.dto.request.LeaveSearchRequest;
import com.ruda.wcp.module.system.userleave.dto.response.LeaveResponse;
import com.ruda.wcp.module.system.userleave.service.UserLeaveService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.controller.UserLeaveController
 * 프로그램 목적: 휴직·복직·퇴사 REST API (/api/system/user-leaves)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "휴직·퇴사")
@Slf4j
@RestController
@RequestMapping("/api/system/user-leaves")
@RequiredArgsConstructor
public class UserLeaveController {

    private final UserLeaveService userLeaveService;

    /**
     * 메소드명 : getLeaves
     * 하는 일  : GET /api/system/user-leaves 요청을 받아 userLeaveService.getLeaves 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<LeaveResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/system/user-leaves 호출
     * </pre>
     */
    @Operation(summary = "휴직·퇴사 신청 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<LeaveResponse>> getLeaves(@Valid @ModelAttribute LeaveSearchRequest condition) {
        log.info("[Controller] UserLeaveController.getLeaves request");
        return CommonResponse.ok(userLeaveService.getLeaves(condition));
    }

    /**
     * 메소드명 : createLeave
     * 하는 일  : POST /api/system/user-leaves 요청을 받아 userLeaveService.createLeave 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - LeaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/system/user-leaves 호출
     * </pre>
     */
    @Operation(summary = "휴직·복직·퇴사 신청 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<LeaveResponse> createLeave(@Valid @RequestBody LeaveSaveRequest request) {
        log.info("[Controller] UserLeaveController.createLeave request");
        return CommonResponse.ok(userLeaveService.createLeave(request));
    }

    /**
     * 메소드명 : approveLeave
     * 하는 일  : POST /api/system/user-leaves/{leaveId}/approval 요청을 받아 userLeaveService.approveLeave 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param leaveId 경로 변수
     * @return 공통 응답(CommonResponse) - LeaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/system/user-leaves/{leaveId}/approval 호출
     * </pre>
     */
    @Operation(summary = "신청 승인 (사원 상태 변경, 퇴사는 계정 사용 중지)")
    @PostMapping("/{leaveId}/approval")
    public CommonResponse<LeaveResponse> approveLeave(@PathVariable @Positive Long leaveId) {
        log.info("[Controller] UserLeaveController.approveLeave request");
        return CommonResponse.ok(userLeaveService.approveLeave(leaveId));
    }

    /**
     * 메소드명 : rejectLeave
     * 하는 일  : POST /api/system/user-leaves/{leaveId}/rejection 요청을 받아 userLeaveService.rejectLeave 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param leaveId 경로 변수
     * @return 공통 응답(CommonResponse) - LeaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/system/user-leaves/{leaveId}/rejection 호출
     * </pre>
     */
    @Operation(summary = "신청 반려")
    @PostMapping("/{leaveId}/rejection")
    public CommonResponse<LeaveResponse> rejectLeave(@PathVariable @Positive Long leaveId) {
        log.info("[Controller] UserLeaveController.rejectLeave request");
        return CommonResponse.ok(userLeaveService.rejectLeave(leaveId));
    }

    /**
     * 메소드명 : cancelLeave
     * 하는 일  : POST /api/system/user-leaves/{leaveId}/cancellation 요청을 받아 userLeaveService.cancelLeave 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param leaveId 경로 변수
     * @return 공통 응답(CommonResponse) - LeaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/system/user-leaves/{leaveId}/cancellation 호출
     * </pre>
     */
    @Operation(summary = "신청 취소")
    @PostMapping("/{leaveId}/cancellation")
    public CommonResponse<LeaveResponse> cancelLeave(@PathVariable @Positive Long leaveId) {
        log.info("[Controller] UserLeaveController.cancelLeave request");
        return CommonResponse.ok(userLeaveService.cancelLeave(leaveId));
    }
}

/* ============================================================================
 * [코드 리뷰] 휴직·복직·퇴사 컨트롤러(/api/system/user-leaves). 신청 목록·등록·승인·반려·취소를 제공한다.
 * - 사용처: 인사 휴직 관리 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
