/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.controller.PortalBoardController
 * 프로그램 목적: 사용자 게시판 API(게시판·게시판별 게시글). 기존 /boards/posts 경로도 유지한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 게시판 탭·정책 2) 목록·등록 3) 기존 화면 경로
 * 코딩 순서 : GET → POST → 기존 경로
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.controller;

import java.util.List;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.api.SaveResponse;
import com.ruda.wcp.module.content.board.dto.request.PortalBoardSearchRequest;
import com.ruda.wcp.module.content.board.dto.request.PortalCommentRequest;
import com.ruda.wcp.module.content.board.dto.request.PortalPostRequest;
import com.ruda.wcp.module.content.board.dto.response.PortalBoardInfoResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalBoardResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalPostResponse;
import com.ruda.wcp.module.content.board.service.PortalBoardService;
import com.ruda.wcp.module.content.board.service.PortalCommentService;
import com.ruda.wcp.module.content.board.service.PortalPostQueryService;
import com.ruda.wcp.module.content.board.service.PortalPostSaveService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/portal/boards")
@RequiredArgsConstructor
public class PortalBoardController {

    private final PortalBoardService boardService;
    private final PortalPostQueryService queryService;
    private final PortalPostSaveService saveService;
    private final PortalCommentService commentService;

    @GetMapping
    public CommonResponse<List<PortalBoardResponse>> boards() {
        return CommonResponse.ok(boardService.boards());
    }

    @GetMapping("/{boardId}")
    public CommonResponse<PortalBoardInfoResponse> info(@PathVariable @Positive Long boardId) {
        return CommonResponse.ok(boardService.info(boardId));
    }

    @GetMapping("/{boardId}/posts")
    public CommonResponse<PageResponse<PortalPostResponse>> boardPosts(@PathVariable @Positive Long boardId,
            @Valid @ModelAttribute PortalBoardSearchRequest condition) {
        condition.setBoardId(boardId);
        return CommonResponse.ok(queryService.posts(condition));
    }

    @PostMapping("/{boardId}/posts")
    public CommonResponse<SaveResponse> createInBoard(@PathVariable @Positive Long boardId,
            @Valid @RequestBody PortalPostRequest request) {
        return CommonResponse.ok(saveService.save(null, request.withBoardId(boardId)));
    }

    // ---- 아래는 기존 화면(brd-post-screen.js)이 호출하는 경로 ----

    @GetMapping("/posts")
    public CommonResponse<PageResponse<PortalPostResponse>> posts(@Valid @ModelAttribute PortalBoardSearchRequest condition) {
        return CommonResponse.ok(queryService.posts(condition));
    }

    @GetMapping("/posts/{id}")
    public CommonResponse<PortalPostResponse> post(@PathVariable @Positive Long id) {
        return CommonResponse.ok(queryService.post(id));
    }

    @PostMapping("/posts")
    public CommonResponse<SaveResponse> create(@Valid @RequestBody PortalPostRequest request) {
        return CommonResponse.ok(saveService.save(null, request));
    }

    @PutMapping("/posts/{id}")
    public CommonResponse<SaveResponse> update(@PathVariable @Positive Long id, @Valid @RequestBody PortalPostRequest request) {
        return CommonResponse.ok(saveService.save(id, request));
    }

    @DeleteMapping("/posts/{id}")
    public CommonResponse<Void> delete(@PathVariable @Positive Long id) {
        saveService.delete(id, null);
        return CommonResponse.ok();
    }

    @PostMapping("/posts/{id}/comments")
    public CommonResponse<Void> comment(@PathVariable @Positive Long id, @Valid @RequestBody PortalCommentRequest request) {
        commentService.add(id, request);
        return CommonResponse.ok();
    }

    @DeleteMapping("/posts/{id}/comments/{commentId}")
    public CommonResponse<Void> deleteComment(@PathVariable @Positive Long id, @PathVariable @Positive Long commentId) {
        commentService.delete(commentId, id);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 요청 전달만. 데이터 흐름: HTTP → Service → CommonResponse.
 *
 * [초보자 핵심 개념]
 * 1) @PathVariable : URL 의 값을 파라미터로 받는다.
 * 2) CSRF : POST·PUT·DELETE 는 토큰이 필요하다(SecurityConfig 기본 적용).
 * ============================================================================
 */
