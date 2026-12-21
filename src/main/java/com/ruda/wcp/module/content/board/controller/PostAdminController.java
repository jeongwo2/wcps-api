package com.ruda.wcp.module.content.board.controller;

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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests;
import com.ruda.wcp.module.content.board.dto.BoardAdminResponses;
import com.ruda.wcp.module.content.board.service.PostModerationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.controller.PostAdminController
 * 프로그램 목적: 게시판 관리(CSM_BRD_MGT) [게시물·댓글 관리] REST 진입점(/api/admin/posts, /api/admin/comments). 업무 로직 없음.
 *  - 작성자 실명 확인은 POST + no-store: 사유를 URL·접근 로그에 남기지 않고 실명 응답이 캐시되지 않게 한다.
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 게시물·댓글 관리(CSM_BRD_MGT)")
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin")
@Validated // @PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class PostAdminController {

    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final PostModerationService service;

    @Operation(summary = "게시물 목록(작성자 마스킹)")
    @GetMapping("/posts")
    public CommonResponse<PageResponse<BoardAdminResponses.PostRow>> getPosts(@Valid @ModelAttribute BoardAdminRequests.PostSearch condition) {
        return CommonResponse.ok(service.getPosts(condition));
    }

    @Operation(summary = "게시물 상태 칩 건수")
    @GetMapping("/posts/summary")
    public CommonResponse<BoardAdminResponses.PostSummary> getSummary(@Valid @ModelAttribute BoardAdminRequests.PostSearch condition) {
        return CommonResponse.ok(service.getSummary(condition));
    }

    @Operation(summary = "게시물 엑셀(본문 제외, 작성자 마스킹)")
    @GetMapping("/posts/export")
    public ResponseEntity<byte[]> exportPosts(@Valid @ModelAttribute BoardAdminRequests.PostSearch condition) {
        ExportFile file = service.exportPosts(condition);
        return ResponseEntity.ok().contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    @Operation(summary = "게시물 상세")
    @GetMapping("/posts/{postId}")
    public CommonResponse<BoardAdminResponses.PostDetail> getPost(@PathVariable @Positive Long postId) {
        return CommonResponse.ok(service.getPost(postId));
    }

    @Operation(summary = "게시물 일괄 조치(숨김·삭제·복구·승인·반려·고정, 건별 결과)")
    @PatchMapping("/posts/status")
    public CommonResponse<BoardAdminResponses.BulkResult> changePosts(@Valid @RequestBody BoardAdminRequests.PostStatus request) {
        return CommonResponse.ok(service.changePosts(request));
    }

    @Operation(summary = "게시물 댓글 목록")
    @GetMapping("/posts/{postId}/comments")
    public CommonResponse<PageResponse<BoardAdminResponses.CommentRow>> getComments(@PathVariable @Positive Long postId,
            @RequestParam(name = "include_deleted", defaultValue = "false") boolean includeDeleted, @Valid @ModelAttribute PageCondition condition) {
        return CommonResponse.ok(service.getComments(postId, includeDeleted, condition));
    }

    @Operation(summary = "댓글 일괄 조치(숨김·숨김해제·삭제·복구)")
    @PatchMapping("/comments/status")
    public CommonResponse<BoardAdminResponses.BulkResult> changeComments(@Valid @RequestBody BoardAdminRequests.CommentStatus request) {
        return CommonResponse.ok(service.changeComments(request));
    }

    @Operation(summary = "작성자 실명 확인(사유 필수, 개인정보 접근 이력)")
    @PostMapping("/posts/{postId}/author-unmask")
    public ResponseEntity<CommonResponse<BoardAdminResponses.AuthorUnmask>> unmask(@PathVariable @Positive Long postId,
            @Valid @RequestBody BoardAdminRequests.Reason request, HttpServletRequest httpRequest) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(CommonResponse.ok(service.unmask(postId, request.reason(), WebRequestUtils.getClientIp(httpRequest))));
    }
}

/* ============================================================================
 * [코드 리뷰] 얇은 Controller. 일괄 조치는 부분 성공 가능하므로 200 + 건별 results 로 응답한다.
 * [초보자 핵심 개념 2가지]
 * 1) 개인정보 응답 no-store: 실명이 들어간 응답은 브라우저·프록시에 캐시되지 않게 한다.
 * 2) 부분 성공: 100건 중 3건이 실패해도 97건은 처리되므로 전체 오류가 아니라 건별 결과로 알려준다.
 * ============================================================================
 */
