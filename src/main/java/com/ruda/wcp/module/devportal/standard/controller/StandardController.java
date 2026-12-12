package com.ruda.wcp.module.devportal.standard.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.ColumnUsage;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardAssignRequest;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardRequestSaveRequest;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardReviewRequest;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardSearchRequest;
import com.ruda.wcp.module.devportal.standard.dto.response.StandardResponses;
import com.ruda.wcp.module.devportal.standard.service.StandardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.standard.controller.StandardController
 * 프로그램 목적: 데이터 표준 조회(DVP_STD_INQ)·내 신청 목록(DVP_STD_REQ)·업무 담당자 검토 REST API(/api/dev/standards) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 개발자·관리자 인가와 신청 규칙은 Service 가 판단한다.
 *  - 사용처    : 표준 조회, 표준 신청 내역, 데이터 표준 검토 화면
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "개발자 포털 - 데이터 표준")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/dev/standards")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class StandardController {

    private static final String STATUS_PATTERN = "REQUESTED|SUPPLEMENT|APPROVED|REJECTED";

    private final StandardService standardService;

    /**
     * 메소드명 : getTerms
     * 하는 일  : GET /api/dev/standards/terms 요청을 받아 standardService.getTerms 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<StandardResponses.Term>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/standards/terms 호출
     * </pre>
     */
    @Operation(summary = "표준 용어 목록(검색)")
    @GetMapping("/terms")
    public CommonResponse<PageResponse<StandardResponses.Term>> getTerms(@Valid @ModelAttribute StandardSearchRequest condition) {
        log.info("[Controller] StandardController.getTerms request");
        return CommonResponse.ok(standardService.getTerms(condition));
    }

    /**
     * 메소드명 : getTermUsages
     * 하는 일  : GET /api/dev/standards/terms/{termId}/usages 요청을 받아 standardService.getTermUsages 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param termId 경로 변수
     * @return 공통 응답(CommonResponse) - List<ColumnUsage>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/standards/terms/{termId}/usages 호출
     * </pre>
     */
    @Operation(summary = "표준 용어 구성 단어")
    @GetMapping("/terms/{termId}/words")
    public CommonResponse<List<StandardResponses.Word>> getTermWords(@PathVariable @Positive Long termId) {
        log.info("[Controller] StandardController.getTermWords request");
        return CommonResponse.ok(standardService.getTermWords(termId));
    }

    @Operation(summary = "표준 용어 사용처(같은 컬럼명을 가진 테이블)")
    @GetMapping("/terms/{termId}/usages")
    public CommonResponse<List<ColumnUsage>> getTermUsages(@PathVariable @Positive Long termId) {
        log.info("[Controller] StandardController.getTermUsages request");
        return CommonResponse.ok(standardService.getTermUsages(termId));
    }

    /**
     * 메소드명 : getWords
     * 하는 일  : GET /api/dev/standards/words 요청을 받아 standardService.getWords 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<StandardResponses.Word>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/standards/words 호출
     * </pre>
     */
    @Operation(summary = "표준 단어 목록(검색)")
    @GetMapping("/words")
    public CommonResponse<PageResponse<StandardResponses.Word>> getWords(@Valid @ModelAttribute StandardSearchRequest condition) {
        log.info("[Controller] StandardController.getWords request");
        return CommonResponse.ok(standardService.getWords(condition));
    }

    /**
     * 메소드명 : getDomains
     * 하는 일  : GET /api/dev/standards/domains 요청을 받아 standardService.getDomains 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<StandardResponses.Domain>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/standards/domains 호출
     * </pre>
     */
    @Operation(summary = "표준 도메인 목록(검색)")
    @GetMapping("/domains")
    public CommonResponse<PageResponse<StandardResponses.Domain>> getDomains(@Valid @ModelAttribute StandardSearchRequest condition) {
        log.info("[Controller] StandardController.getDomains request");
        return CommonResponse.ok(standardService.getDomains(condition));
    }

    /**
     * 메소드명 : getCodes
     * 하는 일  : GET /api/dev/standards/codes 요청을 받아 standardService.getCodes 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<StandardResponses.Code>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/standards/codes 호출
     * </pre>
     */
    @Operation(summary = "표준 코드 목록(공통코드 그룹·상세, 검색)")
    @GetMapping("/codes")
    public CommonResponse<PageResponse<StandardResponses.Code>> getCodes(@Valid @ModelAttribute StandardSearchRequest condition) {
        log.info("[Controller] StandardController.getCodes request");
        return CommonResponse.ok(standardService.getCodes(condition));
    }

    /**
     * 메소드명 : createRequest
     * 하는 일  : POST /api/dev/standards/requests 요청을 받아 standardService.createRequest 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - StandardResponses.Request
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/dev/standards/requests 호출
     * </pre>
     */
    @Operation(summary = "표준 등록 신청(미등록 용어·도메인)")
    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<StandardResponses.Request> createRequest(@Valid @RequestBody StandardRequestSaveRequest request) {
        log.info("[Controller] StandardController.createRequest request");
        return CommonResponse.ok(standardService.createRequest(request));
    }

    /**
     * 메소드명 : getMyRequests
     * 하는 일  : GET /api/dev/standards/requests 요청을 받아 standardService.getMyRequests 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param status 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<StandardResponses.Request>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/standards/requests 호출
     * </pre>
     */
    @Operation(summary = "내 표준 신청 목록(상태 필터)")
    @GetMapping("/requests")
    public CommonResponse<List<StandardResponses.Request>> getMyRequests(
            @RequestParam(required = false) @Pattern(regexp = STATUS_PATTERN) String status) {
        log.info("[Controller] StandardController.getMyRequests request");
        return CommonResponse.ok(standardService.getMyRequests(status));
    }

    /**
     * 메소드명 : resubmitRequest
     * 하는 일  : PUT /api/dev/standards/requests/{reqId} 요청을 받아 standardService.resubmitRequest 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param reqId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - StandardResponses.Request
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/dev/standards/requests/{reqId} 호출
     * </pre>
     */
    @Operation(summary = "보완·반려된 내 신청 수정 후 재신청")
    @PutMapping("/requests/{reqId}")
    public CommonResponse<StandardResponses.Request> resubmitRequest(@PathVariable @Positive Long reqId,
            @Valid @RequestBody StandardRequestSaveRequest request) {
        log.info("[Controller] StandardController.resubmitRequest request");
        return CommonResponse.ok(standardService.resubmitRequest(reqId, request));
    }

    /**
     * 메소드명 : getReviewList
     * 하는 일  : GET /api/dev/standards/reviews 요청을 받아 standardService.getReviewList 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param status 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<StandardResponses.Request>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/standards/reviews 호출
     * </pre>
     */
    @Operation(summary = "검토 대상 신청 목록(업무 담당자, 기본 REQUESTED)")
    @GetMapping("/reviews")
    public CommonResponse<List<StandardResponses.Request>> getReviewList(
            @RequestParam(required = false) @Pattern(regexp = STATUS_PATTERN) String status) {
        log.info("[Controller] StandardController.getReviewList request");
        return CommonResponse.ok(standardService.getReviewList(status));
    }

    /**
     * 메소드명 : review
     * 하는 일  : PATCH /api/dev/standards/requests/{reqId}/review 요청을 받아 standardService.review 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param reqId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - StandardResponses.Request
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/dev/standards/requests/{reqId}/review 호출
     * </pre>
     */
    @Operation(summary = "신청 검토: 승인·보완 요청·반려(업무 담당자). 보완·반려는 의견 필수")
    @PatchMapping("/requests/{reqId}/review")
    public CommonResponse<StandardResponses.Request> review(@PathVariable @Positive Long reqId,
            @Valid @RequestBody StandardReviewRequest request) {
        log.info("[Controller] StandardController.review request");
        return CommonResponse.ok(standardService.review(reqId, request));
    }

    /**
     * 메소드명 : assign
     * 하는 일  : PATCH /api/dev/standards/requests/{reqId}/assignee 요청을 받아 standardService.assign 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param reqId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - StandardResponses.Request
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/dev/standards/requests/{reqId}/assignee 호출
     * </pre>
     */
    @Operation(summary = "신청 업무 담당자 지정·해제(데이터 표준 담당자·최고관리자). 담당자가 지정되면 그 담당자만 검토 목록에서 본다")
    @PatchMapping("/requests/{reqId}/assignee")
    public CommonResponse<StandardResponses.Request> assign(@PathVariable @Positive Long reqId,
            @Valid @RequestBody StandardAssignRequest request) {
        log.info("[Controller] StandardController.assign request");
        return CommonResponse.ok(standardService.assign(reqId, request.assigneeId()));
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 표준 컨트롤러. 데이터 흐름: 요청 → 검증 → StandardService → CommonResponse.
 * - 신청자·상태·검토 값은 요청으로 받지 않는다(DTO 에 필드가 없다).
 *
 * [초보자 핵심 개념 2가지]
 * 1) @ModelAttribute: 쿼리 파라미터(?keyword=&page=)를 한 객체로 묶어 받는다. 페이지 번호·크기 검증도 함께 적용된다.
 * 2) PUT vs PATCH: PUT 은 신청 내용 전체를 새 값으로 바꾸는 재신청, PATCH 는 상태(검토 결과)만 바꾸는 처리에 쓴다.
 * ============================================================================
 */
