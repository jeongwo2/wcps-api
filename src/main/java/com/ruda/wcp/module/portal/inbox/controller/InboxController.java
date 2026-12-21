package com.ruda.wcp.module.portal.inbox.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.portal.inbox.service.InboxService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.inbox.controller.InboxController
 * 프로그램 목적: 알림함(목록·읽음)과 알림 수신 설정 REST API(/api/portal) 요청을 InboxService 로 전달한다.
 *  - 사용처    : 마이페이지 알림함, 알림 설정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "알림함·알림 설정(일반사용자)")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/portal")
@Validated // 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class InboxController {

    private final InboxService inboxService;

    /**
     * 메소드명 : list
     * 하는 일  : GET /api/portal/notifications 요청을 받아 inboxService.list 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<PortalDtos.Notification>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/notifications 호출
     * </pre>
     */
    @Operation(summary = "알림함 목록(전체·미확인)")
    @GetMapping("/notifications")
    public CommonResponse<PageResponse<PortalDtos.Notification>> list(@Valid @ModelAttribute PortalDtos.NotificationSearch condition) {
        log.info("[Controller] InboxController.list request");
        return CommonResponse.ok(inboxService.list(condition));
    }

    /**
     * 메소드명 : markRead
     * 하는 일  : PATCH /api/portal/notifications/read 요청을 받아 inboxService.markRead 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Integer
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/portal/notifications/read 호출
     * </pre>
     */
    @Operation(summary = "선택 알림 읽음 처리(변경된 건수 반환)")
    @PatchMapping("/notifications/read")
    public CommonResponse<Integer> markRead(@Valid @RequestBody PortalDtos.NotificationReadRequest request) {
        log.info("[Controller] InboxController.markRead request");
        return CommonResponse.ok(inboxService.markRead(request));
    }

    /**
     * 메소드명 : markAllRead
     * 하는 일  : PATCH /api/portal/notifications/read-all 요청을 받아 inboxService.markAllRead 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - Integer
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/portal/notifications/read-all 호출
     * </pre>
     */
    @Operation(summary = "전체 알림 읽음 처리(변경된 건수 반환)")
    @PatchMapping("/notifications/read-all")
    public CommonResponse<Integer> markAllRead() {
        log.info("[Controller] InboxController.markAllRead request");
        return CommonResponse.ok(inboxService.markAllRead());
    }

    /**
     * 메소드명 : getSettings
     * 하는 일  : GET /api/portal/notification-settings 요청을 받아 inboxService.getSettings 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - List<PortalDtos.NotificationSetting>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/portal/notification-settings 호출
     * </pre>
     */
    @Operation(summary = "알림 수신 설정 조회(분류별)")
    @GetMapping("/notification-settings")
    public CommonResponse<List<PortalDtos.NotificationSetting>> getSettings() {
        log.info("[Controller] InboxController.getSettings request");
        return CommonResponse.ok(inboxService.getSettings());
    }

    /**
     * 메소드명 : saveSettings
     * 하는 일  : PUT /api/portal/notification-settings 요청을 받아 inboxService.saveSettings 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - List<PortalDtos.NotificationSetting>
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/portal/notification-settings 호출
     * </pre>
     */
    @Operation(summary = "알림 수신 설정 저장(분류별)")
    @PutMapping("/notification-settings")
    public CommonResponse<List<PortalDtos.NotificationSetting>> saveSettings(
            @Valid @RequestBody PortalDtos.NotificationSettingRequest request) {
        log.info("[Controller] InboxController.saveSettings request");
        return CommonResponse.ok(inboxService.saveSettings(request));
    }
}

/* ============================================================================
 * [코드 리뷰] 알림함 컨트롤러. 데이터 흐름: 요청 → 검증 → InboxService → CommonResponse. 읽음 경로는 고정 경로(/read, /read-all)로 둔다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) PATCH: 알림의 읽음 상태 일부만 바꾸므로 PUT(전체 교체)이 아니라 PATCH 를 쓴다.
 * 2) 본인 범위: 알림 ID 를 받아도 Service·SQL 이 로그인 사용자의 알림만 바꾼다.
 * ============================================================================
 */
