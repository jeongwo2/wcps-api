package com.ruda.wcp.module.content.notification.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.content.notification.dto.request.NotificationHistorySearchRequest;
import com.ruda.wcp.module.content.notification.dto.request.NotificationTemplateSaveRequest;
import com.ruda.wcp.module.content.notification.dto.request.NotificationTemplateSearchRequest;
import com.ruda.wcp.module.content.notification.dto.response.NotificationHistoryResponse;
import com.ruda.wcp.module.content.notification.dto.response.NotificationTemplateResponse;
import com.ruda.wcp.module.content.notification.service.NotificationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.controller.NotificationController
 * 프로그램 목적: 알림 템플릿·발송 이력 REST API (/api/content/notification-*)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "알림 운영")
@Slf4j
@RestController
@RequestMapping("/api/content")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * 메소드명 : getTemplates
     * 하는 일  : GET /api/content/notification-templates 요청을 받아 notificationService.getTemplates 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<NotificationTemplateResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/content/notification-templates 호출
     * </pre>
     */
    @Operation(summary = "알림 템플릿 목록 조회")
    @GetMapping("/notification-templates")
    public CommonResponse<PageResponse<NotificationTemplateResponse>> getTemplates(
            @Valid @ModelAttribute NotificationTemplateSearchRequest condition) {
        log.info("[Controller] NotificationController.getTemplates request");
        return CommonResponse.ok(notificationService.getTemplates(condition));
    }

    /**
     * 메소드명 : createTemplate
     * 하는 일  : POST /api/content/notification-templates 요청을 받아 notificationService.createTemplate 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - NotificationTemplateResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/content/notification-templates 호출
     * </pre>
     */
    @Operation(summary = "알림 템플릿 등록")
    @PostMapping("/notification-templates")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<NotificationTemplateResponse> createTemplate(@Valid @RequestBody NotificationTemplateSaveRequest request) {
        log.info("[Controller] NotificationController.createTemplate request");
        return CommonResponse.ok(notificationService.createTemplate(request));
    }

    /**
     * 메소드명 : updateTemplate
     * 하는 일  : PUT /api/content/notification-templates/{ntcnTmplId} 요청을 받아 notificationService.updateTemplate 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param ntcnTmplId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - NotificationTemplateResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/content/notification-templates/{ntcnTmplId} 호출
     * </pre>
     */
    @Operation(summary = "알림 템플릿 수정")
    @PutMapping("/notification-templates/{ntcnTmplId}")
    public CommonResponse<NotificationTemplateResponse> updateTemplate(@PathVariable @Positive Long ntcnTmplId,
            @Valid @RequestBody NotificationTemplateSaveRequest request) {
        log.info("[Controller] NotificationController.updateTemplate request");
        return CommonResponse.ok(notificationService.updateTemplate(ntcnTmplId, request));
    }

    /**
     * 메소드명 : deleteTemplate
     * 하는 일  : DELETE /api/content/notification-templates/{ntcnTmplId} 요청을 받아 notificationService.deleteTemplate 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param ntcnTmplId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/content/notification-templates/{ntcnTmplId} 호출
     * </pre>
     */
    @Operation(summary = "알림 템플릿 삭제 (발송 이력이 없을 때만)")
    @DeleteMapping("/notification-templates/{ntcnTmplId}")
    public CommonResponse<Void> deleteTemplate(@PathVariable @Positive Long ntcnTmplId) {
        log.info("[Controller] NotificationController.deleteTemplate request");
        notificationService.deleteTemplate(ntcnTmplId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : getHistories
     * 하는 일  : GET /api/content/notification-histories 요청을 받아 notificationService.getHistories 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<NotificationHistoryResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/content/notification-histories 호출
     * </pre>
     */
    @Operation(summary = "알림 발송 이력 조회")
    @GetMapping("/notification-histories")
    public CommonResponse<PageResponse<NotificationHistoryResponse>> getHistories(
            @Valid @ModelAttribute NotificationHistorySearchRequest condition) {
        log.info("[Controller] NotificationController.getHistories request");
        return CommonResponse.ok(notificationService.getHistories(condition));
    }

    /**
     * 메소드명 : requestRetry
     * 하는 일  : PATCH /api/content/notification-histories/{ntcnHisId}/retry 요청을 받아 notificationService.requestRetry 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param ntcnHisId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/content/notification-histories/{ntcnHisId}/retry 호출
     * </pre>
     */
    @Operation(summary = "실패한 발송 건 재발송 요청 (재발송 대기로 전환)")
    @PatchMapping("/notification-histories/{ntcnHisId}/retry")
    public CommonResponse<Void> requestRetry(@PathVariable @Positive Long ntcnHisId) {
        log.info("[Controller] NotificationController.requestRetry request");
        notificationService.requestRetry(ntcnHisId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 알림 컨트롤러(/api/content). 템플릿 CRUD, 발송 이력 조회, 실패 건 재발송 요청.
 * - 사용처: 알림 템플릿·발송 이력 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
