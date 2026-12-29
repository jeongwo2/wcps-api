package com.ruda.wcp.module.support.inquiry.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.api.SaveResponse;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryBaseRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryCancelRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryCloseRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquirySearchRequest;
import com.ruda.wcp.module.support.inquiry.dto.request.InquiryUpdateRequest;
import com.ruda.wcp.module.support.inquiry.dto.response.InquiryDetailResponse;
import com.ruda.wcp.module.support.inquiry.dto.response.InquiryListResponse;
import com.ruda.wcp.module.support.inquiry.service.InquiryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.controller.InquiryController
 * 프로그램 목적: CMN_HELP 사용자 문의 REST 계약. 인증·CSRF는 기존 보안 필터를 그대로 거친다.
 * 주요 기능: 본인 목록·상세·등록·수정·취소 / 코딩 순서: 검증 → Service → CommonResponse
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
@Tag(name = "내 문의")
@Slf4j
@RestController // JSON 입출력
@RequestMapping("/api/support/inquiries") // context-path /wcps는 서버 설정
@RequiredArgsConstructor
public class InquiryController {
    private final InquiryService service;

    /**
     * 메소드명 : getInquiries
     * 하는 일  : GET /api/support/inquiries 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<InquiryListResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/support/inquiries 호출
     * </pre>
     */
    @Operation(summary = "내 문의 목록")
    @GetMapping // 소유자는 서버에서 결정
    public CommonResponse<PageResponse<InquiryListResponse>> getInquiries(@Valid @ModelAttribute InquirySearchRequest condition) {
        log.info("[Controller] InquiryController.getInquiries request");
        return CommonResponse.ok(service.getInquiries(condition));
    }

    /**
     * 메소드명 : getInquiry
     * 하는 일  : GET /api/support/inquiries/{inquiryId} 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param inquiryId 경로 변수
     * @return 공통 응답(CommonResponse) - InquiryDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/support/inquiries/{inquiryId} 호출
     * </pre>
     */
    @Operation(summary = "내 문의 상세·답변")
    @GetMapping("/{inquiryId}") // 타인은 404
    public CommonResponse<InquiryDetailResponse> getInquiry(@PathVariable @Positive Long inquiryId) {
        log.info("[Controller] InquiryController.getInquiry request");
        return CommonResponse.ok(service.getInquiry(inquiryId));
    }

    /**
     * 메소드명 : createInquiry
     * 하는 일  : POST /api/support/inquiries 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/support/inquiries 호출
     * </pre>
     */
    @Operation(summary = "문의 접수")
    @PostMapping // CSRF 필수
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<SaveResponse> createInquiry(@Valid @RequestBody InquiryBaseRequest request) {
        log.info("[Controller] InquiryController.createInquiry request");
        return CommonResponse.ok(service.createInquiry(request));
    }

    /**
     * 메소드명 : updateInquiry
     * 하는 일  : PUT /api/support/inquiries/{inquiryId} 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param inquiryId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/support/inquiries/{inquiryId} 호출
     * </pre>
     */
    @Operation(summary = "접수 문의 수정")
    @PutMapping("/{inquiryId}") // 본인·접수·버전 조건
    public CommonResponse<SaveResponse> updateInquiry(@PathVariable @Positive Long inquiryId,
                                                   @Valid @RequestBody InquiryUpdateRequest request) {
        log.info("[Controller] InquiryController.updateInquiry request");
        return CommonResponse.ok(service.updateInquiry(inquiryId, request));
    }

    /**
     * 메소드명 : cancelInquiry
     * 하는 일  : PATCH /api/support/inquiries/{inquiryId}/cancel 요청을 받아결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param inquiryId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/support/inquiries/{inquiryId}/cancel 호출
     * </pre>
     */
    @Operation(summary = "접수 문의 취소")
    @PatchMapping("/{inquiryId}/cancel") // 물리 삭제 없음
    public CommonResponse<SaveResponse> cancelInquiry(@PathVariable @Positive Long inquiryId,
                                                   @Valid @RequestBody InquiryCancelRequest request) {
        log.info("[Controller] InquiryController.cancelInquiry request");
        return CommonResponse.ok(service.cancelInquiry(inquiryId, request));
    }

    /**
     * 메소드명 : closeInquiry
     * 하는 일  : PATCH /api/support/inquiries/{inquiryId}/close 요청을 받아 답변 완료 문의를 종료(해결 처리)한다.
     * @param inquiryId 경로 변수
     * @param request 요청 본문(버전)
     * @return 공통 응답(CommonResponse) - SaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 [해결됐어요] 버튼
     * </pre>
     */
    @Operation(summary = "답변 완료 문의 종료(해결됐어요)")
    @PatchMapping("/{inquiryId}/close") // 본인·답변 완료·버전 조건
    public CommonResponse<SaveResponse> closeInquiry(@PathVariable @Positive Long inquiryId,
                                                  @Valid @RequestBody InquiryCloseRequest request) {
        log.info("[Controller] InquiryController.closeInquiry request");
        return CommonResponse.ok(service.closeInquiry(inquiryId, request));
    }
}

/* [코드 리뷰] Controller에는 업무 규칙과 개별 예외 처리를 두지 않는다.
 * [초보자 핵심 개념] Valid는 DTO 검증을 실행한다. 서버 권한 검사는 화면 버튼과 무관하게 적용된다. */
