/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.controller.PortalCommentController
 * 프로그램 목적: 댓글 수정·삭제 API.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 수정 2) 삭제
 * 코딩 순서 : PUT → DELETE
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.module.content.board.dto.request.PortalCommentRequest;
import com.ruda.wcp.module.content.board.service.PortalCommentService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/portal/comments")
@RequiredArgsConstructor
public class PortalCommentController {

    private final PortalCommentService commentService;

    @PutMapping("/{id}")
    public CommonResponse<Void> update(@PathVariable @Positive Long id, @Valid @RequestBody PortalCommentRequest request) {
        commentService.update(id, request);
        return CommonResponse.ok();
    }

    @DeleteMapping("/{id}")
    public CommonResponse<Void> delete(@PathVariable @Positive Long id) {
        commentService.delete(id, null);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 댓글 수정·삭제. 데이터 흐름: HTTP → Service.
 *
 * [초보자 핵심 개념]
 * 1) IDOR 방지 : Service 가 작성자 본인인지 확인한다.
 * 2) REST : 자원(댓글)에 HTTP 메서드로 동작을 표현한다.
 * ============================================================================
 */
