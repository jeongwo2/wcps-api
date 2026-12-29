package com.ruda.wcp.module.master.partner.controller;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Action;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Detail;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Duplicate;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Lookup;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.RequestDetail;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.RequestInput;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.RequestRow;
import com.ruda.wcp.module.master.partner.dto.PartnerPortalModels.Row;
import com.ruda.wcp.module.master.partner.dto.PartnerRequests;
import com.ruda.wcp.module.master.partner.service.PartnerPortalService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: PartnerPortalController.java
 * 프로그램 목적: 직원이 거래처를 찾고, 등록·변경을 결재로 요청하는 API (화면 MYW_BP_INQ)
 * -----------------------------------------------------------------------
 * 주요 기능 : 거래처 조회·상세·중복 확인, 검색 팝업, 내 요청 등록·목록·상세·회수
 * 코딩 순서 : 1) 주소(URL)와 입력 검증 선언  2) Service 호출  3) CommonResponse 로 감싸 반환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS  최초작성, 검색 팝업에 '매출·매입' 거래처 포함
 * ============================================================================
 */
@RestController // 반환값을 JSON 으로 바꿔 응답한다
@Validated // @PathVariable·@RequestParam 의 제약(@Positive 등)도 검사한다
@RequestMapping("/api")
@RequiredArgsConstructor // final 필드를 받는 생성자를 만들어 Service 를 주입(DI)받는다
public class PartnerPortalController {
    private final PartnerPortalService service;

    /** 거래처 찾기 탭: 사용 중 거래처를 페이지 단위로 돌려준다. */
    @GetMapping("/portal/partners")
    public CommonResponse<PageResponse<Row>> search(@Valid @ModelAttribute PartnerRequests.Search query) {
        return CommonResponse.ok(service.search(query));
    }

    /** 다른 화면이 여는 검색 팝업: 목록과 '더 보기'가 있는지(hasNext)를 돌려준다. */
    @GetMapping("/com/partners/lookup")
    public CommonResponse<Lookup> lookup(@Valid @ModelAttribute PartnerRequests.Search query) {
        query.includeBoth(); // 매출처·매입처를 골라도 '매출·매입' 거래처가 나와야 한다.
        PageResponse<Row> page = service.search(query);
        boolean hasNext = page.page() < page.totalPages();
        return CommonResponse.ok(new Lookup(page.content(), hasNext));
    }

    /** 거래처 상세(읽기 전용). */
    @GetMapping("/portal/partners/{id}")
    public CommonResponse<Detail> detail(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.detail(id));
    }

    /** 등록 요청 전에 사업자등록번호가 이미 있는지 확인한다. */
    @GetMapping("/portal/partners/duplicate-check")
    public CommonResponse<Duplicate> duplicate(@RequestParam("biz_reg_no") @Size(max = 12) String number) {
        return CommonResponse.ok(service.duplicate(number));
    }

    /** 내 요청 목록. 상태를 지정하지 않으면 전체를 보여 준다. */
    @GetMapping("/portal/partner-requests")
    public CommonResponse<PageResponse<RequestRow>> requests(
            @RequestParam(name = "status_code", required = false)
            @Pattern(regexp = "REQUESTED|APPROVED|REJECTED|CANCELED") String status,
            @Valid @ModelAttribute PageCondition page) {
        return CommonResponse.ok(service.requests(status, page));
    }

    /** 등록·변경 요청. 바로 저장하지 않고 결재를 올린다. */
    @PostMapping("/portal/partner-requests")
    @ResponseStatus(HttpStatus.CREATED) // 새로 만들었으므로 201 로 응답
    public CommonResponse<Action> create(@Valid @RequestBody RequestInput input) {
        return CommonResponse.ok(service.create(input));
    }

    /** 내 요청 상세(반려 사유, 회수 가능 여부 포함). */
    @GetMapping("/portal/partner-requests/{id}")
    public CommonResponse<RequestDetail> requestDetail(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.requestDetail(id));
    }

    /** 아직 아무도 결재하지 않은 내 요청을 되돌려 받는다. */
    @PostMapping("/portal/partner-requests/{id}/cancel")
    public CommonResponse<Action> cancel(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.cancel(id));
    }
}

/*
 * [코드 리뷰]
 * - 기능: 거래처 조회·요청 API. 업무 판단은 모두 Service 가 한다.
 * - 데이터 흐름: 요청 -> 입력 검증 -> PartnerPortalService -> CommonResponse(JSON)
 * - 개선점: TODO:[개선안] 검색 팝업 API 를 별도 Controller 로 나누면 주소와 파일이 1:1 로 맞는다.
 * [초보자 핵심 개념]
 * 1) @Valid : 요청 객체의 @NotBlank·@Size 규칙을 Service 호출 전에 검사한다. 어기면 400.
 * 2) @PathVariable 은 주소 안의 값, @RequestParam 은 ?뒤의 값, @RequestBody 는 본문(JSON)이다.
 */
