package com.ruda.wcp.module.document.shared.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.document.shared.dto.*;
import com.ruda.wcp.module.document.shared.service.SharedDocumentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.document.shared.controller.SharedDocumentController
 * 프로그램 목적: 내 문서·공유 문서함 REST API(/api/portal/documents)의 요청을 받아 SharedDocumentService 로 전달한다.
 *  - 책임      : 요청 검증(@Positive)과 응답 변환만 한다. 소유자·공유 권한은 Service 에서 다시 검증한다.
 *  - 사용처    : 내 문서·공유 문서함 화면(DOC_SHR_MGT)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Slf4j
@RestController
@RequestMapping("/api/portal/documents")
@RequiredArgsConstructor
public class SharedDocumentController {
    private final SharedDocumentService service;
    /** 내가 소유한 문서와 공유 현황. */
    @GetMapping("/mine")
    public CommonResponse<List<DocumentResponse>> mine() {
        log.info("[Controller] SharedDocumentController.mine request"); return CommonResponse.ok(service.mine()); }
    /** 나에게 공유된 문서. */
    @GetMapping("/shared")
    public CommonResponse<List<DocumentResponse>> shared() {
        log.info("[Controller] SharedDocumentController.shared request"); return CommonResponse.ok(service.shared()); }
    /** 소유하거나 유효하게 공유받은 문서의 상세 메타데이터. */
    @GetMapping("/{id}")
    public CommonResponse<DocumentResponse> detail(@PathVariable @Positive Long id) {
        return CommonResponse.ok(service.detail(id));
    }
    /** 공유 대상으로 고를 수 있는 사용자. */
    @GetMapping("/users")
    public CommonResponse<List<DocumentUserResponse>> users() {
        log.info("[Controller] SharedDocumentController.users request"); return CommonResponse.ok(service.users()); }
    /** 파일 업로드 (multipart). 형식·크기 검증은 Service 가 한다. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CommonResponse<DocumentResponse> upload(@RequestParam("file") MultipartFile file) {
        log.info("[Controller] SharedDocumentController.upload request");
        return CommonResponse.ok(service.upload(file));
    }
    /** 문서 삭제 (소유자만). */
    @DeleteMapping("/{id}")
    public CommonResponse<Void> delete(@PathVariable @Positive Long id) {
        log.info("[Controller] SharedDocumentController.delete request");
        service.delete(id); return CommonResponse.ok();
    }
    /** 공유 추가·변경 (소유자만). 이미 공유 중이면 권한·만료일을 바꾼다. */
    @PutMapping("/{id}/shares")
    public CommonResponse<Void> share(@PathVariable @Positive Long id, @Valid @RequestBody DocumentShareRequest input) {
        log.info("[Controller] SharedDocumentController.share request");
        service.share(id, input); return CommonResponse.ok();
    }
    /** 공유 해제 (소유자만). */
    @DeleteMapping("/{id}/shares/{userId}")
    public CommonResponse<Void> unshare(@PathVariable @Positive Long id, @PathVariable @Positive Long userId) {
        log.info("[Controller] SharedDocumentController.unshare request");
        service.unshare(id, userId); return CommonResponse.ok();
    }
    /** 파일 내용 교체 (소유자 또는 EDIT 공유자). 이름·확장자는 유지한다. */
    @PutMapping(value = "/{id}/content", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CommonResponse<Void> replace(@PathVariable @Positive Long id, @RequestParam("file") MultipartFile file) {
        log.info("[Controller] SharedDocumentController.replace request");
        service.replace(id, file); return CommonResponse.ok();
    }
    /** 다운로드. 첨부로 내려보내며 no-store·nosniff 헤더로 브라우저가 내용을 해석하지 못하게 한다. */
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable @Positive Long id) {
        log.info("[Controller] SharedDocumentController.download request");
        var file = service.download(id);
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header("Content-Disposition", SecureFileUtils.attachmentHeader(file.name()))
                .header("Cache-Control", "no-store").header("X-Content-Type-Options", "nosniff")
                .body(file.bytes());
    }
}


/* ============================================================================
 * [코드 리뷰] 내 문서 컨트롤러(/api/portal/documents). 업로드·공유·내용 교체·다운로드·삭제를 SharedDocumentService 에 전달한다.
 * - 사용처: 내 문서·공유 문서함 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
