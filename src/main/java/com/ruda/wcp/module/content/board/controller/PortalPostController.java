/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.controller.PortalPostController
 * 프로그램 목적: 게시글 단위 API(상세·수정·삭제·임시저장·추천·댓글).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 게시글 2) 추천 3) 댓글
 * 코딩 순서 : drafts → 상세 → like → comments
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.SaveResponse;
import com.ruda.wcp.module.content.board.PortalBoardCodes;
import com.ruda.wcp.module.content.board.dto.request.PortalCommentRequest;
import com.ruda.wcp.module.content.board.dto.request.PortalPostRequest;
import com.ruda.wcp.module.content.board.dto.response.PortalCommentPageResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalLikeResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalPostResponse;
import com.ruda.wcp.module.content.board.service.PortalCommentService;
import com.ruda.wcp.module.content.board.service.PortalLikeService;
import com.ruda.wcp.module.content.board.service.PortalPostQueryService;
import com.ruda.wcp.module.content.board.service.PortalPostSaveService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/portal/posts")
@RequiredArgsConstructor
public class PortalPostController {

    private final PortalPostQueryService queryService;
    private final PortalPostSaveService saveService;
    private final PortalLikeService likeService;
    private final PortalCommentService commentService;

    @GetMapping("/drafts")
    public CommonResponse<List<PortalPostResponse>> drafts(@RequestParam(required = false) @Positive Long boardId) {
        return CommonResponse.ok(queryService.drafts(boardId));
    }

    @GetMapping("/{id}")
    public CommonResponse<PortalPostResponse> post(@PathVariable @Positive Long id) {
        return CommonResponse.ok(queryService.post(id));
    }

    @PutMapping("/{id}")
    public CommonResponse<SaveResponse> update(@PathVariable @Positive Long id, @Valid @RequestBody PortalPostRequest request) {
        return CommonResponse.ok(saveService.save(id, request));
    }

    @DeleteMapping("/{id}")
    public CommonResponse<Void> delete(@PathVariable @Positive Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime version) {
        saveService.delete(id, version);
        return CommonResponse.ok();
    }

    @PostMapping("/{id}/like")
    public CommonResponse<PortalLikeResponse> like(@PathVariable @Positive Long id) {
        return CommonResponse.ok(likeService.like(id));
    }

    @DeleteMapping("/{id}/like")
    public CommonResponse<PortalLikeResponse> unlike(@PathVariable @Positive Long id) {
        return CommonResponse.ok(likeService.unlike(id));
    }

    @GetMapping("/{id}/comments")
    public CommonResponse<PortalCommentPageResponse> comments(@PathVariable @Positive Long id,
            @RequestParam(required = false) @Positive Long cursor,
            @RequestParam(defaultValue = "50") @Min(1) @Max(PortalBoardCodes.COMMENT_PAGE_MAX) int size) {
        return CommonResponse.ok(commentService.list(id, cursor, size));
    }

    @PostMapping("/{id}/comments")
    public CommonResponse<SaveResponse> addComment(@PathVariable @Positive Long id,
            @Valid @RequestBody PortalCommentRequest request) {
        return CommonResponse.ok(new SaveResponse(commentService.add(id, request), null));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 요청 전달. 데이터 흐름: HTTP → Service.
 *
 * [초보자 핵심 개념]
 * 1) @RequestParam : 쿼리 문자열 값을 받는다.
 * 2) @Min/@Max : 지나치게 큰 요청을 거부한다.
 * ============================================================================
 */
