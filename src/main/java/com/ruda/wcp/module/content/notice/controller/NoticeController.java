package com.ruda.wcp.module.content.notice.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.PatchMapping;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import com.ruda.wcp.module.content.notice.dto.request.NoticeSaveRequest;
import com.ruda.wcp.module.content.notice.dto.request.NoticeSearchRequest;
import com.ruda.wcp.module.content.notice.dto.request.NoticeStatusRequest;
import com.ruda.wcp.module.content.notice.dto.response.NoticeResponse;
import com.ruda.wcp.module.content.notice.service.NoticeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.controller.NoticeController
 * 프로그램 목적: 공지 관리 REST API (/api/content/notices)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "공지 관리")
@Slf4j
@RestController
@RequestMapping("/api/content/notices")
@RequiredArgsConstructor
public class NoticeController {

    private final NoticeService noticeService;

    /**
     * 메소드명 : getNotices
     * 하는 일  : GET /api/content/notices 요청을 받아 noticeService.getNotices 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<NoticeResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/content/notices 호출
     * </pre>
     */
    @Operation(summary = "공지 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<NoticeResponse>> getNotices(@Valid @ModelAttribute NoticeSearchRequest condition) {
        log.info("[Controller] NoticeController.getNotices request");
        return CommonResponse.ok(noticeService.getNotices(condition));
    }

    /**
     * 메소드명 : createNotice
     * 하는 일  : POST /api/content/notices 요청을 받아 noticeService.createNotice 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - NoticeResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/content/notices 호출
     * </pre>
     */
    @Operation(summary = "공지 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<NoticeResponse> createNotice(@Valid @RequestBody NoticeSaveRequest request) {
        log.info("[Controller] NoticeController.createNotice request");
        return CommonResponse.ok(noticeService.createNotice(request));
    }

    /**
     * 메소드명 : updateNotice
     * 하는 일  : PUT /api/content/notices/{noticeId} 요청을 받아 noticeService.updateNotice 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param noticeId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - NoticeResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/content/notices/{noticeId} 호출
     * </pre>
     */
    @Operation(summary = "공지 수정")
    @PutMapping("/{noticeId}")
    public CommonResponse<NoticeResponse> updateNotice(@PathVariable @Positive Long noticeId, @Valid @RequestBody NoticeSaveRequest request) {
        log.info("[Controller] NoticeController.updateNotice request");
        return CommonResponse.ok(noticeService.updateNotice(noticeId, request));
    }

    /**
     * 메소드명 : updateStatus
     * 하는 일  : PATCH /api/content/notices/{noticeId}/status 요청을 받아 noticeService.updateStatus 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param noticeId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/content/notices/{noticeId}/status 호출
     * </pre>
     */
    @Operation(summary = "공지 게시 상태 변경 (게시·게시중지)")
    @PatchMapping("/{noticeId}/status")
    public CommonResponse<Void> updateStatus(@PathVariable @Positive Long noticeId, @Valid @RequestBody NoticeStatusRequest request) {
        log.info("[Controller] NoticeController.updateStatus request");
        noticeService.updateStatus(noticeId, request);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : deleteNotice
     * 하는 일  : DELETE /api/content/notices/{noticeId} 요청을 받아 noticeService.deleteNotice 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param noticeId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/content/notices/{noticeId} 호출
     * </pre>
     */
    @Operation(summary = "공지 삭제")
    @DeleteMapping("/{noticeId}")
    public CommonResponse<Void> deleteNotice(@PathVariable @Positive Long noticeId) {
        log.info("[Controller] NoticeController.deleteNotice request");
        noticeService.deleteNotice(noticeId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 공지 관리 컨트롤러(/api/content/notices). 목록·등록·수정·상태 변경·삭제(관리자).
 * - 사용처: 공지 관리 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
