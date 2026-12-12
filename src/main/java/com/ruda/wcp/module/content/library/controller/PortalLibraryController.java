package com.ruda.wcp.module.content.library.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.content.library.dto.response.PortalLibraryResponse;
import com.ruda.wcp.module.content.library.service.PortalLibraryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.controller.PortalLibraryController
 * 프로그램 목적: 사용자 포털 사내 자료실 REST API (/api/portal/library) - 로그인한 사용자가 자료 목록 조회·다운로드
 *  - 관리용 API(/api/content/library-files, 최고관리자 전용)와 분리한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.23  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "사내 자료실(사용자)")
@Slf4j
@RestController
@RequestMapping("/api/portal/library")
@RequiredArgsConstructor
@Validated
public class PortalLibraryController {

    private final PortalLibraryService service;

    @Operation(summary = "사내 자료 목록 조회")
    @GetMapping
    public CommonResponse<List<PortalLibraryResponse>> list() {
        log.info("[Controller] PortalLibraryController.list request");
        return CommonResponse.ok(service.list());
    }

    /** 다운로드. 첨부로 내려보내며 no-store·nosniff 헤더로 브라우저가 내용을 해석하지 못하게 한다. */
    @Operation(summary = "사내 자료 파일 다운로드")
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable @Positive Long id) {
        log.info("[Controller] PortalLibraryController.download request");
        var file = service.download(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header("Content-Disposition", SecureFileUtils.attachmentHeader(file.name()))
                .header("Cache-Control", "no-store").header("X-Content-Type-Options", "nosniff")
                .body(file.bytes());
    }
}
