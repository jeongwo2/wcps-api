/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.controller.PortalNoticeController
 * 프로그램 목적: 사용자 공지 REST API (/api/portal/notices). 관리용 API 와 분리하며 내가 대상인 게시 중 공지만 보인다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·요약 2) 상세 3) 첨부 일괄 받기
 * 코딩 순서 : list → summary → detail → archive
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.notice.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.content.attachment.service.AttachmentDownloadService;
import com.ruda.wcp.module.content.notice.dto.request.NoticePortalSearchRequest;
import com.ruda.wcp.module.content.notice.dto.response.NoticePortalPageResponse;
import com.ruda.wcp.module.content.notice.dto.response.NoticePortalResponse;
import com.ruda.wcp.module.content.notice.dto.response.NoticeSummaryResponse;
import com.ruda.wcp.module.content.notice.service.NoticePortalService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@Tag(name = "공지 조회(사용자)")
@RestController
@RequestMapping("/api/portal/notices")
@RequiredArgsConstructor
public class PortalNoticeController {

    private final NoticePortalService noticeService;
    private final AttachmentDownloadService downloadService;

    @Operation(summary = "게시 중인 공지 목록 조회")
    @GetMapping
    public CommonResponse<NoticePortalPageResponse> getNotices(@Valid @ModelAttribute NoticePortalSearchRequest condition) {
        return CommonResponse.ok(noticeService.list(condition));
    }

    @Operation(summary = "공지 탭 건수 조회")
    @GetMapping("/summary")
    public CommonResponse<NoticeSummaryResponse> summary(@Valid @ModelAttribute NoticePortalSearchRequest condition) {
        return CommonResponse.ok(noticeService.summary(condition));
    }

    @Operation(summary = "공지 상세 조회 (조회수는 사람·날짜당 1회)")
    @GetMapping("/{noticeId}")
    public CommonResponse<NoticePortalResponse> getNotice(@PathVariable @Positive Long noticeId,
            @Valid @ModelAttribute NoticePortalSearchRequest condition) {
        return CommonResponse.ok(noticeService.detail(noticeId, condition));
    }

    @Operation(summary = "공지 첨부 ZIP 내려받기")
    @GetMapping("/{noticeId}/files/archive")
    public ResponseEntity<byte[]> archive(@PathVariable @Positive Long noticeId) {
        ExportFile zip = downloadService.noticeArchive(noticeId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(zip.fileName()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(zip.content());
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 요청 전달. 데이터 흐름: HTTP → Service → 응답.
 *
 * [초보자 핵심 개념]
 * 1) @ModelAttribute : 쿼리 파라미터를 객체로 묶는다.
 * 2) ResponseEntity : 파일처럼 헤더를 직접 정해야 할 때 쓴다.
 * ============================================================================
 */
