package com.ruda.wcp.module.content.board.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.content.board.dto.request.BoardPostSearchRequest;
import com.ruda.wcp.module.content.board.dto.request.BoardPostStatusRequest;
import com.ruda.wcp.module.content.board.dto.response.BoardPostResponse;
import com.ruda.wcp.module.content.board.service.BoardService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.controller.BoardController
 * 프로그램 목적: 게시물 관리 REST API (/api/content/board-posts)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "게시판·게시물 관리")
@Slf4j
@RestController
@RequestMapping("/api/content/board-posts")
@RequiredArgsConstructor
public class BoardController {

    private final BoardService boardService;

    /**
     * 메소드명 : getPosts
     * 하는 일  : GET /api/content/board-posts 요청을 받아 boardService.getPosts 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<BoardPostResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/content/board-posts 호출
     * </pre>
     */
    @Operation(summary = "게시물 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<BoardPostResponse>> getPosts(@Valid @ModelAttribute BoardPostSearchRequest condition) {
        log.info("[Controller] BoardController.getPosts request");
        return CommonResponse.ok(boardService.getPosts(condition));
    }

    /**
     * 메소드명 : updatePostStatus
     * 하는 일  : PATCH /api/content/board-posts/{postId}/status 요청을 받아 boardService.updatePostStatus 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param postId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/content/board-posts/{postId}/status 호출
     * </pre>
     */
    @Operation(summary = "게시물 상태 변경 (블라인드·해제)")
    @PatchMapping("/{postId}/status")
    public CommonResponse<Void> updatePostStatus(@PathVariable @Positive Long postId,
            @Valid @RequestBody BoardPostStatusRequest request) {
        log.info("[Controller] BoardController.updatePostStatus request");
        boardService.updatePostStatus(postId, request);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : deletePost
     * 하는 일  : DELETE /api/content/board-posts/{postId} 요청을 받아 boardService.deletePost 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param postId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/content/board-posts/{postId} 호출
     * </pre>
     */
    @Operation(summary = "게시물 삭제")
    @DeleteMapping("/{postId}")
    public CommonResponse<Void> deletePost(@PathVariable @Positive Long postId) {
        log.info("[Controller] BoardController.deletePost request");
        boardService.deletePost(postId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 게시물 모니터링 컨트롤러(/api/content/board-posts). 목록·블라인드 상태 변경·삭제만 있다.
 * - 사용처: 관리자 게시물 모니터링 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
