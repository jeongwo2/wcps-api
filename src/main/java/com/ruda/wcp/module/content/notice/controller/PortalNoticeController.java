package com.ruda.wcp.module.content.notice.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.content.notice.dto.request.NoticeSearchRequest;
import com.ruda.wcp.module.content.notice.dto.response.NoticeResponse;
import com.ruda.wcp.module.content.notice.service.NoticeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.controller.PortalNoticeController
 * 프로그램 목적: 사용자용 공지 조회 REST API (/api/portal/notices) - 로그인한 사용자가 게시 중인 공지만 조회한다
 *  - 관리용 API(/api/content/notices, 최고관리자 전용)와 분리한다. 숨김 공지는 목록·상세 모두 나오지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.18  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "공지 조회(사용자)")
@Slf4j
@RestController
@RequestMapping("/api/portal/notices")
@RequiredArgsConstructor
public class PortalNoticeController {

    private final NoticeService noticeService;

    /**
     * 메소드명 : getNotices
     * 하는 일  : GET /api/portal/notices 요청을 받아 noticeService.getPublishedNotices 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<NoticeResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/notices 호출
     * </pre>
     */
    @Operation(summary = "게시 중인 공지 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<NoticeResponse>> getNotices(@Valid @ModelAttribute NoticeSearchRequest condition) {
        log.info("[Controller] PortalNoticeController.getNotices request");
        return CommonResponse.ok(noticeService.getPublishedNotices(condition));
    }

    /**
     * 메소드명 : getNotice
     * 하는 일  : GET /api/portal/notices/{noticeId} 요청을 받아 noticeService.getPublishedNotice 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param noticeId 경로 변수
     * @return 공통 응답(CommonResponse) - NoticeResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/notices/{noticeId} 호출
     * </pre>
     */
    @Operation(summary = "게시 중인 공지 상세 조회 (조회수 1 증가)")
    @GetMapping("/{noticeId}")
    public CommonResponse<NoticeResponse> getNotice(@PathVariable @Positive Long noticeId) {
        log.info("[Controller] PortalNoticeController.getNotice request");
        return CommonResponse.ok(noticeService.getPublishedNotice(noticeId));
    }
}

/* ============================================================================
 * [코드 리뷰] 사용자 공지 컨트롤러(/api/portal/notices). 게시 중인 공지 목록·상세만 제공한다(로그인 사용자).
 * - 사용처: 공지 보기 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
