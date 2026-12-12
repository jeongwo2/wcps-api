package com.ruda.wcp.module.auth.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.auth.dto.request.AccountRequestSearchRequest;
import com.ruda.wcp.module.auth.dto.request.AccountRequestSubmission;
import com.ruda.wcp.module.auth.dto.request.AccountRequestUpdateRequest;
import com.ruda.wcp.module.auth.dto.response.AccountRequestDetailResponse;
import com.ruda.wcp.module.auth.dto.response.AccountRequestListResponse;
import com.ruda.wcp.module.auth.service.AccountRequestService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/**
 * 로그인 전 계정 요청과 관리자 검토 API.
 */
@Tag(name = "계정 요청")
@Slf4j
@RestController
@RequestMapping("/api/auth")
@Validated
@RequiredArgsConstructor
public class AccountRequestController {
    private final AccountRequestService service;

    /**
     * 메소드명 : submit
     * 하는 일  : POST /api/auth/account-requests 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/auth/account-requests 호출
     * </pre>
     */
    @Operation(summary = "가입·ID 확인·비밀번호 재설정 요청 접수")
    @PostMapping("/account-requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommonResponse<Void> submit(@Valid @RequestBody AccountRequestSubmission request) {
        log.info("[Controller] AccountRequestController.submit request");
        service.submit(request);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : list
     * 하는 일  : GET /api/auth/admin/account-requests 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @param request 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - PageResponse<AccountRequestListResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/auth/admin/account-requests 호출
     * </pre>
     */
    @Operation(summary = "계정 요청 목록(최고관리자)")
    @GetMapping("/admin/account-requests")
    public CommonResponse<PageResponse<AccountRequestListResponse>> list(
            @Valid @ModelAttribute AccountRequestSearchRequest condition,
            HttpServletRequest request) {
        log.info("[Controller] AccountRequestController.list request");
        return CommonResponse.ok(service.list(condition, WebRequestUtils.getClientIp(request)));
    }

    /**
     * 메소드명 : get
     * 하는 일  : GET /api/auth/admin/account-requests/{authRequestId} 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param authRequestId 경로 변수
     * @param request 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - AccountRequestDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/auth/admin/account-requests/{authRequestId} 호출
     * </pre>
     */
    @Operation(summary = "계정 요청 상세(최고관리자)")
    @GetMapping("/admin/account-requests/{authRequestId}")
    public CommonResponse<AccountRequestDetailResponse> get(
            @PathVariable @Positive Long authRequestId, HttpServletRequest request) {
        log.info("[Controller] AccountRequestController.get request");
        return CommonResponse.ok(service.get(authRequestId, WebRequestUtils.getClientIp(request)));
    }

    /**
     * 메소드명 : update
     * 하는 일  : PUT /api/auth/admin/account-requests/{authRequestId} 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param authRequestId 경로 변수
     * @param update 요청 본문(Bean Validation 검증 대상)
     * @param request 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - AccountRequestDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/auth/admin/account-requests/{authRequestId} 호출
     * </pre>
     */
    @Operation(summary = "계정 요청 처리(최고관리자)")
    @PutMapping("/admin/account-requests/{authRequestId}")
    public CommonResponse<AccountRequestDetailResponse> update(
            @PathVariable @Positive Long authRequestId,
            @Valid @RequestBody AccountRequestUpdateRequest update,
            HttpServletRequest request) {
        log.info("[Controller] AccountRequestController.update request");
        return CommonResponse.ok(service.update(authRequestId, update, WebRequestUtils.getClientIp(request)));
    }
}
