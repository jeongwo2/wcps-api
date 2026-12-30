package com.ruda.wcp.module.adminportal.contentadmin.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.adminportal.contentadmin.dto.ContentDtos;
import com.ruda.wcp.module.adminportal.contentadmin.ContentPatterns;
import com.ruda.wcp.module.adminportal.contentadmin.service.BannerService;
import com.ruda.wcp.module.adminportal.contentadmin.service.FaqService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.contentadmin.controller.PortalContentController
 * 프로그램 목적: 일반사용자 화면용 FAQ 조회·배너/팝업 노출 REST API(/api/portal/faqs, /api/portal/banners) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 로그인 확인은 Service 가 한다. 읽기 전용이다.
 *  - 사용처    : 소통 > FAQ 화면, 포털 홈의 배너·팝업
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "포털 - FAQ·배너/팝업")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class PortalContentController {

    private final FaqService faqService;
    private final BannerService bannerService;

    /**
     * 메소드명 : getFaqs
     * 하는 일  : GET /api/portal/faqs 요청을 받아 faqService.getFaqs 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<ContentDtos.Faq>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/faqs 호출
     * </pre>
     */
    @Operation(summary = "FAQ 목록(분류·검색, 질문 중심)")
    @GetMapping("/faqs")
    public CommonResponse<PageResponse<ContentDtos.Faq>> getFaqs(@Valid @ModelAttribute ContentDtos.FaqSearch condition) {
        log.info("[Controller] PortalContentController.getFaqs request");
        if (condition.getSort() == null) {
            condition.setSort("popular");
        }
        return CommonResponse.ok(faqService.getFaqs(condition));
    }

    @Operation(summary = "FAQ 분류별 건수")
    @GetMapping("/faqs/categories")
    public CommonResponse<ContentDtos.FaqCategories> getFaqCategories(
            @RequestParam(required = false) @Size(max = 50) String keyword) {
        return CommonResponse.ok(faqService.getCategories(keyword));
    }

    @Operation(summary = "자주 찾는 FAQ")
    @GetMapping("/faqs/top")
    public CommonResponse<List<ContentDtos.FaqTop>> getTopFaqs(
            @RequestParam(defaultValue = "5") @Min(1) @Max(10) int size) {
        return CommonResponse.ok(faqService.getTop(size));
    }

    @Operation(summary = "FAQ 질문 자동완성")
    @GetMapping("/faqs/suggest")
    public CommonResponse<ContentDtos.FaqSuggestions> suggestFaqs(
            @RequestParam @NotBlank @Size(min = 1, max = 50) String keyword) {
        return CommonResponse.ok(faqService.getSuggestions(keyword));
    }

    /**
     * 메소드명 : getFaq
     * 하는 일  : GET /api/portal/faqs/{faqId} 요청을 받아 faqService.getFaq 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param faqId 경로 변수
     * @return 공통 응답(CommonResponse) - ContentDtos.Faq
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/faqs/{faqId} 호출
     * </pre>
     */
    @Operation(summary = "FAQ 상세(답변 포함, 조회수 증가)")
    @GetMapping("/faqs/{faqId}")
    public CommonResponse<ContentDtos.Faq> getFaq(@PathVariable @Positive Long faqId) {
        log.info("[Controller] PortalContentController.getFaq request");
        return CommonResponse.ok(faqService.getFaq(faqId, true));
    }

    /**
     * 메소드명 : getBanners
     * 하는 일  : GET /api/portal/banners 요청을 받아 bannerService.getActive 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param position 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<ContentDtos.Banner>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/banners 호출
     * </pre>
     */
    @Operation(summary = "오늘 노출 중인 배너·팝업(위치 필터)")
    @GetMapping("/banners")
    public CommonResponse<List<ContentDtos.Banner>> getBanners(
            @RequestParam(required = false) @Pattern(regexp = ContentPatterns.BANNER_POSITION) String position) {
        log.info("[Controller] PortalContentController.getBanners request");
        return CommonResponse.ok(bannerService.getActive(position));
    }
}

/* ============================================================================
 * [코드 리뷰] 사용자 콘텐츠 컨트롤러. 데이터 흐름: 요청 → 검증 → FaqService / BannerService → CommonResponse.
 *
 * [초보자 핵심 개념 2가지]
 * 1) GET 이 데이터를 바꾸는 경우: FAQ 상세는 조회수를 올리므로 엄밀히는 부작용이 있다. 중요한 데이터가 아니라 허용하지만 일반 규칙은 아니다.
 * 2) 읽기 전용 포털 API: 사용자는 조회만 하므로 변경 API 는 두지 않는다.
 * ============================================================================
 */
