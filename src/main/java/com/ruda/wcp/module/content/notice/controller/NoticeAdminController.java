package com.ruda.wcp.module.content.notice.controller;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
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
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminResponses;
import com.ruda.wcp.module.content.notice.service.NoticeAdminQueryService;
import com.ruda.wcp.module.content.notice.service.NoticeAdminSaveService;
import com.ruda.wcp.module.content.notice.service.NoticePinService;
import com.ruda.wcp.module.content.notice.service.NoticeReadService;
import com.ruda.wcp.module.content.notice.service.NoticeStatusService;
import com.ruda.wcp.global.validation.YesNo;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.controller.NoticeAdminController
 * 프로그램 목적: 공지사항 관리(CSM_NOTI_MGT) REST API. 요청 검증 후 Service 에 위임하고 공통 응답으로 감싼다(업무 로직 없음).
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 공지사항 관리(CSM_NOTI_MGT)")
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin/notices")
@Validated // @PathVariable·@RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class NoticeAdminController {

    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final NoticeAdminQueryService queryService;
    private final NoticeAdminSaveService saveService;
    private final NoticeStatusService statusService;
    private final NoticePinService pinService;
    private final NoticeReadService readService;

    @Operation(summary = "공지 목록(고정 우선)")
    @GetMapping
    public CommonResponse<PageResponse<NoticeAdminResponses.NoticeRow>> getNotices(@Valid @ModelAttribute NoticeAdminRequests.NoticeSearch condition) {
        return CommonResponse.ok(queryService.getNotices(condition));
    }

    @Operation(summary = "상태 칩 건수")
    @GetMapping("/summary")
    public CommonResponse<NoticeAdminResponses.NoticeSummary> getSummary(@Valid @ModelAttribute NoticeAdminRequests.NoticeSearch condition) {
        return CommonResponse.ok(queryService.getSummary(condition));
    }

    @Operation(summary = "예상 대상 인원")
    @GetMapping("/target-count")
    public CommonResponse<NoticeAdminResponses.TargetCount> getTargetCount(
            @RequestParam @Pattern(regexp = "^(ALL|DEPT)$") String scope,
            @RequestParam(name = "dept_ids", required = false) @Size(max = NoticeAdminRequests.MAX_TARGETS) List<@Positive Long> deptIds,
            @RequestParam(name = "include_sub_yn", defaultValue = "Y") @YesNo String includeSubYn) {
        return CommonResponse.ok(queryService.getTargetCount(scope, deptIds, includeSubYn));
    }

    @Operation(summary = "공지 엑셀(본문 제외, 최대 10,000건)")
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportNotices(@Valid @ModelAttribute NoticeAdminRequests.NoticeSearch condition) {
        return xlsx(queryService.exportNotices(condition));
    }

    @Operation(summary = "공지 상세")
    @GetMapping("/{noticeId}")
    public CommonResponse<NoticeAdminResponses.NoticeDetail> getNotice(@PathVariable @Positive Long noticeId) {
        return CommonResponse.ok(queryService.getNotice(noticeId));
    }

    @Operation(summary = "공지 등록(임시저장 또는 게시)")
    @PostMapping("/preview")
    public CommonResponse<PreviewBody> preview(@Valid @RequestBody PreviewBody request) {
        return CommonResponse.ok(new PreviewBody(saveService.previewBody(request.body())));
    }

    public record PreviewBody(@Size(max = 20000) String body) {}

    @PostMapping
    public CommonResponse<NoticeAdminResponses.SaveResult> createNotice(@Valid @RequestBody NoticeAdminRequests.NoticeSave request) {
        return CommonResponse.ok(saveService.saveNotice(null, request));
    }

    @Operation(summary = "공지 수정(version 필수)")
    @PutMapping("/{noticeId}")
    public CommonResponse<NoticeAdminResponses.SaveResult> updateNotice(@PathVariable @Positive Long noticeId,
            @Valid @RequestBody NoticeAdminRequests.NoticeSave request) {
        return CommonResponse.ok(saveService.saveNotice(noticeId, request));
    }

    @Operation(summary = "상태 일괄 조치(게시종료·숨김·삭제·복구, 건별 결과)")
    @PatchMapping("/status")
    public CommonResponse<NoticeAdminResponses.BulkResult> changeStatus(@Valid @RequestBody NoticeAdminRequests.StatusChange request) {
        return CommonResponse.ok(statusService.changeStatus(request));
    }

    @Operation(summary = "고정 순서 저장(전체 원자 처리)")
    @PatchMapping("/pins")
    public CommonResponse<NoticeAdminResponses.CountResult> savePins(@Valid @RequestBody NoticeAdminRequests.PinSave request) {
        return CommonResponse.ok(pinService.savePins(request));
    }

    @Operation(summary = "열람 현황(부서별 집계 + 명단 이름 마스킹)")
    @GetMapping("/{noticeId}/reads")
    public CommonResponse<NoticeAdminResponses.ReadView> getReads(@PathVariable @Positive Long noticeId,
            @Valid @ModelAttribute NoticeAdminRequests.ReadSearch condition) {
        return CommonResponse.ok(readService.getReads(noticeId, condition));
    }

    @Operation(summary = "열람 명단 엑셀(사유 필수, 개인정보 접근 이력)")
    @PostMapping("/{noticeId}/reads/export")
    public ResponseEntity<byte[]> exportReaders(@PathVariable @Positive Long noticeId, @Valid @RequestBody NoticeAdminRequests.ReadExport request,
            HttpServletRequest httpRequest) {
        return xlsx(readService.exportReaders(noticeId, request, WebRequestUtils.getClientIp(httpRequest)));
    }

    @Operation(summary = "공지 변경 이력")
    @GetMapping("/{noticeId}/histories")
    public CommonResponse<PageResponse<NoticeAdminResponses.HistoryItem>> getHistories(@PathVariable @Positive Long noticeId,
            @Valid @ModelAttribute PageCondition condition) {
        return CommonResponse.ok(queryService.getHistories(noticeId, condition));
    }

    /** 엑셀 응답. 개인정보가 들어갈 수 있어 캐시하지 않는다. */
    private static ResponseEntity<byte[]> xlsx(ExportFile file) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 관리 API 13개. 검증(@Valid, @Pattern, @Positive)만 하고 업무는 Service 에 위임한다.
 * - 데이터 흐름: 요청 → Bean Validation → Notice*Service(조회·저장·상태·고정·열람) → CommonResponse / 엑셀 바이트(no-store)
 * - 개선점: TODO:[개선안] 명단 엑셀 요청 빈도 제한(Rate limit).
 * [초보자 핵심 개념]
 * 1) @Validated: 경로·쿼리 파라미터에도 제약 어노테이션이 동작하게 한다.
 * 2) no-store: 개인정보 응답이 브라우저·프록시에 저장되지 않게 하는 캐시 헤더.
 * ============================================================================
 */
