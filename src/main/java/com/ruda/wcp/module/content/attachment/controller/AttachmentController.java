/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.attachment.controller.AttachmentController
 * 프로그램 목적: 공통 첨부 API.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 업로드 2) 다운로드 3) 미리보기
 * 코딩 순서 : POST → GET
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.attachment.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.content.attachment.dto.AttachmentResponse;
import com.ruda.wcp.module.content.attachment.service.AttachmentDownloadService;
import com.ruda.wcp.module.content.attachment.service.AttachmentService;

import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/com/files")
@RequiredArgsConstructor
public class AttachmentController {

    private final AttachmentService attachmentService;
    private final AttachmentDownloadService downloadService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CommonResponse<AttachmentResponse> upload(@RequestParam("file") MultipartFile file,
            @RequestParam(required = false) @Positive Long fileGrpId) {
        return CommonResponse.ok(attachmentService.upload(file, fileGrpId));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable @Positive Long id) {
        ExportFile file = downloadService.download(id);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(file.content());
    }

    @GetMapping("/{id}/preview")
    public ResponseEntity<byte[]> preview(@PathVariable @Positive Long id) {
        AttachmentDownloadService.Preview preview = downloadService.preview(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(preview.mimeType())) // 업로드 때 서버가 판정한 값
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header("X-Content-Type-Options", "nosniff")
                .body(preview.file().content());
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 파일 요청 전달. 데이터 흐름: HTTP → Service → 바이트 응답.
 *
 * [초보자 핵심 개념]
 * 1) multipart : 파일 업로드에 쓰는 요청 형식.
 * 2) Content-Disposition : 저장할지 화면에 보일지 브라우저에 알려 준다.
 * ============================================================================
 */
