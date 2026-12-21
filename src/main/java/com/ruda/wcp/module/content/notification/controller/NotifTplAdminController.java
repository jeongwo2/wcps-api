package com.ruda.wcp.module.content.notification.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.content.notification.dto.NotifTplRequests;
import com.ruda.wcp.module.content.notification.dto.NotifTplResponses;
import com.ruda.wcp.module.content.notification.service.NotifChannelConfigService;
import com.ruda.wcp.module.content.notification.service.NotifTplAdminService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.controller.NotifTplAdminController
 * 프로그램 목적: 알림 템플릿 관리(CSM_MSG_TPL) REST API. 요청 검증 후 Service 에 위임하고 공통 응답으로 감싼다(업무 로직 없음).
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 알림 템플릿 관리(CSM_MSG_TPL)")
@RestController // JSON 응답 Controller
@RequestMapping("/api/com")
@Validated // @PathVariable·@RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class NotifTplAdminController {

    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
    private static final String TYPES = "^(APPR|ATT|LEAVE|CAL|SVC|STD|BRD)$";

    private final NotifTplAdminService service;
    private final NotifChannelConfigService configService;

    @Operation(summary = "템플릿 목록")
    @GetMapping("/notification-templates")
    public CommonResponse<NotifTplResponses.TplList> getTemplates(@Valid @ModelAttribute NotifTplRequests.TplSearch condition) {
        return CommonResponse.ok(service.getTemplates(condition));
    }

    @Operation(summary = "템플릿 코드 중복 확인")
    @GetMapping("/notification-templates/check-code")
    public CommonResponse<NotifTplResponses.Availability> checkCode(
            @RequestParam(name = "tpl_code") @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,29}$") String tplCode) {
        return CommonResponse.ok(service.checkCode(tplCode));
    }

    @Operation(summary = "알림유형별 허용 변수")
    @GetMapping("/notification-templates/variables")
    public CommonResponse<List<NotifTplResponses.Variable>> getVariables(
            @RequestParam(name = "notif_type_code", required = false) @Pattern(regexp = TYPES) String type) {
        return CommonResponse.ok(service.getVariables(type));
    }

    @Operation(summary = "본인 테스트 수신처와 남은 횟수")
    @GetMapping("/notification-templates/test-send/targets")
    public CommonResponse<NotifTplResponses.TestTargets> getTestTargets() {
        return CommonResponse.ok(service.getTestTargets());
    }

    @Operation(summary = "템플릿 목록 엑셀(본문 제외)")
    @GetMapping("/notification-templates/excel")
    public ResponseEntity<byte[]> exportTemplates(@Valid @ModelAttribute NotifTplRequests.TplSearch condition) {
        ExportFile file = service.exportTemplates(condition);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName())).body(file.content());
    }

    @Operation(summary = "템플릿 상세")
    @GetMapping("/notification-templates/{tplId}")
    public CommonResponse<NotifTplResponses.TplDetail> getTemplate(@PathVariable @Positive Long tplId) {
        return CommonResponse.ok(service.getTemplate(tplId));
    }

    @Operation(summary = "최근 30일 발송 현황")
    @GetMapping("/notification-templates/{tplId}/usage")
    public CommonResponse<NotifTplResponses.Usage> getUsage(@PathVariable @Positive Long tplId) {
        return CommonResponse.ok(service.getUsage(tplId));
    }

    @Operation(summary = "템플릿 변경 이력")
    @GetMapping("/notification-templates/{tplId}/histories")
    public CommonResponse<PageResponse<NotifTplResponses.HistRow>> getHistories(@PathVariable @Positive Long tplId,
            @Valid @ModelAttribute NotifTplRequests.HistSearch condition) {
        return CommonResponse.ok(service.getHistories(tplId, condition));
    }

    @Operation(summary = "템플릿 등록")
    @PostMapping("/notification-templates")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<NotifTplResponses.SaveResult> createTemplate(@Valid @RequestBody NotifTplRequests.TplSave request) {
        return CommonResponse.ok(service.saveTemplate(null, request));
    }

    @Operation(summary = "템플릿 수정(version 필수)")
    @PutMapping("/notification-templates/{tplId}")
    public CommonResponse<NotifTplResponses.SaveResult> updateTemplate(@PathVariable @Positive Long tplId,
            @Valid @RequestBody NotifTplRequests.TplSave request) {
        return CommonResponse.ok(service.saveTemplate(tplId, request));
    }

    @Operation(summary = "사용중지·사용재개")
    @PatchMapping("/notification-templates/use")
    public CommonResponse<NotifTplResponses.UseResult> changeUse(@Valid @RequestBody NotifTplRequests.UseChange request) {
        return CommonResponse.ok(service.changeUse(request));
    }

    @Operation(summary = "미리보기(저장 안 함)")
    @PostMapping("/notification-templates/preview")
    public CommonResponse<NotifTplResponses.PreviewResult> preview(@Valid @RequestBody NotifTplRequests.Preview request) {
        return CommonResponse.ok(service.preview(request));
    }

    @Operation(summary = "테스트 발송(로그인 본인에게만)")
    @PostMapping("/notification-templates/test-send")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public CommonResponse<NotifTplResponses.TestResult> testSend(@Valid @RequestBody NotifTplRequests.TestSend request) {
        return CommonResponse.ok(service.testSend(request));
    }

    @Operation(summary = "채널 공통 설정 조회")
    @GetMapping("/notification-channels/config")
    public CommonResponse<NotifTplResponses.ChannelConfig> getConfig() {
        return CommonResponse.ok(configService.getConfig());
    }

    @Operation(summary = "채널 공통 설정 저장(version)")
    @PutMapping("/notification-channels/config")
    public CommonResponse<NotifTplResponses.ConfigSaveResult> saveConfig(@Valid @RequestBody NotifTplRequests.ConfigSave request) {
        return CommonResponse.ok(configService.saveConfig(request));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 알림 템플릿 관리 API 15개. 고정 경로(/use, /variables 등)는 {tplId} 보다 구체적이라 먼저 매칭된다. 검증만 하고 업무는 Service 에 위임한다.
 * - 데이터 흐름: 요청 → Bean Validation → Service → CommonResponse / 엑셀 바이트(no-store).
 *
 * [초보자 핵심 개념 2가지]
 * 1) 경로 우선순위: 더 구체적인 경로가 먼저 선택되므로 /use 가 {tplId} 로 잘못 해석되지 않는다.
 * 2) 202 Accepted: 테스트 발송은 전송 완료가 아니라 접수까지만 알린다.
 * ============================================================================
 */
