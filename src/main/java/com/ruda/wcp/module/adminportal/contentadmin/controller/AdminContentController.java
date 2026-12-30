package com.ruda.wcp.module.adminportal.contentadmin.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.adminportal.contentadmin.dto.ContentDtos;
import com.ruda.wcp.module.adminportal.contentadmin.service.BannerService;
import com.ruda.wcp.module.adminportal.contentadmin.service.FaqService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import com.ruda.wcp.module.adminportal.contentadmin.ContentPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.contentadmin.controller.AdminContentController
 * 프로그램 목적: FAQ 관리·배너·팝업 관리 REST API(/api/admin/faqs, /api/admin/banners) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 최고관리자 인가는 Service 가 판단한다.
 *  - 사용처    : 관리자 FAQ·Q&A 관리, 배너·팝업 관리 화면
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - FAQ·배너/팝업")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin")
@Validated // @RequestParam·@PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class AdminContentController {

    private final FaqService faqService;
    private final BannerService bannerService;

    /**
     * 메소드명 : getFaqs
     * 하는 일  : GET /api/admin/faqs 요청을 받아 faqService.getFaqsAdmin 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<ContentDtos.Faq>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/faqs 호출
     * </pre>
     */
    @Operation(summary = "FAQ 관리 목록(분류·검색)")
    @GetMapping("/faqs")
    public CommonResponse<PageResponse<ContentDtos.Faq>> getFaqs(@Valid @ModelAttribute ContentDtos.FaqSearch condition) {
        log.info("[Controller] AdminContentController.getFaqs request");
        return CommonResponse.ok(faqService.getFaqsAdmin(condition));
    }

    /**
     * 메소드명 : getFaq
     * 하는 일  : GET /api/admin/faqs/{faqId} 요청을 받아 faqService.getFaqAdmin 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param faqId 경로 변수
     * @return 공통 응답(CommonResponse) - ContentDtos.Faq
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/faqs/{faqId} 호출
     * </pre>
     */
    @Operation(summary = "FAQ 상세(조회수 증가 없음)")
    @GetMapping("/faqs/{faqId}")
    public CommonResponse<ContentDtos.Faq> getFaq(@PathVariable @Positive Long faqId) {
        log.info("[Controller] AdminContentController.getFaq request");
        return CommonResponse.ok(faqService.getFaqAdmin(faqId));
    }

    /**
     * 메소드명 : createFaq
     * 하는 일  : POST /api/admin/faqs 요청을 받아 faqService.createFaq 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - ContentDtos.Faq
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/admin/faqs 호출
     * </pre>
     */
    @Operation(summary = "FAQ 등록")
    @PostMapping("/faqs")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<ContentDtos.Faq> createFaq(@Valid @RequestBody ContentDtos.FaqSave request) {
        log.info("[Controller] AdminContentController.createFaq request");
        return CommonResponse.ok(faqService.createFaq(request));
    }

    /**
     * 메소드명 : updateFaq
     * 하는 일  : PUT /api/admin/faqs/{faqId} 요청을 받아 faqService.updateFaq 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param faqId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - ContentDtos.Faq
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/admin/faqs/{faqId} 호출
     * </pre>
     */
    @Operation(summary = "FAQ 수정")
    @PutMapping("/faqs/{faqId}")
    public CommonResponse<ContentDtos.Faq> updateFaq(@PathVariable @Positive Long faqId, @Valid @RequestBody ContentDtos.FaqSave request) {
        log.info("[Controller] AdminContentController.updateFaq request");
        return CommonResponse.ok(faqService.updateFaq(faqId, request));
    }

    /**
     * 메소드명 : deleteFaq
     * 하는 일  : DELETE /api/admin/faqs/{faqId} 요청을 받아 faqService.deleteFaq 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param faqId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/admin/faqs/{faqId} 호출
     * </pre>
     */
    @Operation(summary = "FAQ 삭제(사용 안 함 처리)")
    @DeleteMapping("/faqs/{faqId}")
    public CommonResponse<Void> deleteFaq(@PathVariable @Positive Long faqId) {
        log.info("[Controller] AdminContentController.deleteFaq request");
        faqService.deleteFaq(faqId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : getBanners
     * 하는 일  : GET /api/admin/banners 요청을 받아 bannerService.getAdminList 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param type 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<ContentDtos.Banner>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/admin/banners 호출
     * </pre>
     */
    @Operation(summary = "배너·팝업 관리 목록(유형 필터)")
    @GetMapping("/banners")
    public CommonResponse<List<ContentDtos.Banner>> getBanners(@RequestParam(required = false) @Pattern(regexp = ContentPatterns.BANNER_TYPE) String type) {
        log.info("[Controller] AdminContentController.getBanners request");
        return CommonResponse.ok(bannerService.getAdminList(type));
    }

    /**
     * 메소드명 : createBanner
     * 하는 일  : POST /api/admin/banners 요청을 받아 bannerService.createBanner 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - ContentDtos.Banner
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/admin/banners 호출
     * </pre>
     */
    @Operation(summary = "배너·팝업 등록(이동 주소는 내부 경로 또는 https 만)")
    @PostMapping("/banners")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<ContentDtos.Banner> createBanner(@Valid @RequestBody ContentDtos.BannerSave request) {
        log.info("[Controller] AdminContentController.createBanner request");
        return CommonResponse.ok(bannerService.createBanner(request));
    }

    /**
     * 메소드명 : updateBanner
     * 하는 일  : PUT /api/admin/banners/{bannerId} 요청을 받아 bannerService.updateBanner 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param bannerId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - ContentDtos.Banner
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/admin/banners/{bannerId} 호출
     * </pre>
     */
    @Operation(summary = "배너·팝업 수정")
    @PutMapping("/banners/{bannerId}")
    public CommonResponse<ContentDtos.Banner> updateBanner(@PathVariable @Positive Long bannerId, @Valid @RequestBody ContentDtos.BannerSave request) {
        log.info("[Controller] AdminContentController.updateBanner request");
        return CommonResponse.ok(bannerService.updateBanner(bannerId, request));
    }

    /**
     * 메소드명 : deleteBanner
     * 하는 일  : DELETE /api/admin/banners/{bannerId} 요청을 받아 bannerService.deleteBanner 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param bannerId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/admin/banners/{bannerId} 호출
     * </pre>
     */
    @Operation(summary = "배너·팝업 삭제(사용 안 함 처리)")
    @DeleteMapping("/banners/{bannerId}")
    public CommonResponse<Void> deleteBanner(@PathVariable @Positive Long bannerId) {
        log.info("[Controller] AdminContentController.deleteBanner request");
        bannerService.deleteBanner(bannerId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 관리자 콘텐츠 컨트롤러. 데이터 흐름: 요청 → 검증 → FaqService / BannerService → CommonResponse.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 관리 API 와 사용자 API 분리: 같은 데이터를 /api/admin(관리)과 /api/portal(조회)로 나눠 권한 규칙이 섞이지 않게 한다.
 * 2) 교차 필드 검증(@AssertTrue): 유형과 위치처럼 두 값의 조합이 맞는지 DTO 안에서 함께 확인한다.
 * ============================================================================
 */
