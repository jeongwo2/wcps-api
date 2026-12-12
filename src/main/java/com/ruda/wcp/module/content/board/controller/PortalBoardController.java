package com.ruda.wcp.module.content.board.controller;

import lombok.extern.slf4j.Slf4j;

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
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.response.SaveResponse;
import com.ruda.wcp.module.content.board.dto.request.PortalBoardSearchRequest;
import com.ruda.wcp.module.content.board.dto.request.PortalCommentRequest;
import com.ruda.wcp.module.content.board.dto.request.PortalPostRequest;
import com.ruda.wcp.module.content.board.dto.response.PortalBoardResponse;
import com.ruda.wcp.module.content.board.dto.response.PortalPostResponse;
import com.ruda.wcp.module.content.board.service.PortalBoardService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.controller.PortalBoardController
 * 프로그램 목적: 로그인 사용자 게시판(CMN_BRD_POST)의 REST API(/api/portal/boards) 요청을 검증해 PortalBoardService 로 전달한다.
 *  - 책임      : 요청 검증(@Valid·@Positive)과 응답 변환만 한다. 작성자 본인 검증 등 업무 규칙은 Service 가 판단한다.
 *  - 사용처    : 게시판 화면 (게시판·게시글 목록, 상세, 등록·수정·삭제, 댓글)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Slf4j
@RestController // JSON 응답
@RequestMapping("/api/portal/boards")
@RequiredArgsConstructor
public class PortalBoardController {
    private final PortalBoardService service;

    /** 게시판 목록. */
    @GetMapping
    public CommonResponse<List<PortalBoardResponse>> boards() {
        log.info("[Controller] PortalBoardController.boards request");
        return CommonResponse.ok(service.boards());
    }
    /** 게시글 목록 (검색 조건·페이징). */
    @GetMapping("/posts")
    public CommonResponse<PageResponse<PortalPostResponse>> posts(@Valid @ModelAttribute PortalBoardSearchRequest condition) {
        log.info("[Controller] PortalBoardController.posts request");
        return CommonResponse.ok(service.posts(condition));
    }
    /** 게시글 상세 (조회수 증가, 댓글 포함). */
    @GetMapping("/posts/{id}")
    public CommonResponse<PortalPostResponse> post(@PathVariable @Positive Long id) {
        log.info("[Controller] PortalBoardController.post request");
        return CommonResponse.ok(service.post(id));
    }
    /** 게시글 등록. */
    @PostMapping("/posts")
    public CommonResponse<SaveResponse> create(@Valid @RequestBody PortalPostRequest request) {
        log.info("[Controller] PortalBoardController.create request");
        return CommonResponse.ok(service.save(null, request));
    }
    /** 게시글 수정 (작성자만). */
    @PutMapping("/posts/{id}")
    public CommonResponse<SaveResponse> update(@PathVariable @Positive Long id, @Valid @RequestBody PortalPostRequest request) {
        log.info("[Controller] PortalBoardController.update request");
        return CommonResponse.ok(service.save(id, request));
    }
    /** 게시글 삭제 (작성자만). */
    @DeleteMapping("/posts/{id}")
    public CommonResponse<Void> delete(@PathVariable @Positive Long id) {
        log.info("[Controller] PortalBoardController.delete request");
        service.delete(id);
        return CommonResponse.ok();
    }
    /** 댓글 등록. */
    @PostMapping("/posts/{id}/comments")
    public CommonResponse<Void> comment(@PathVariable @Positive Long id, @Valid @RequestBody PortalCommentRequest request) {
        log.info("[Controller] PortalBoardController.comment request");
        service.addComment(id, request);
        return CommonResponse.ok();
    }
    /** 댓글 삭제 (작성자만). */
    @DeleteMapping("/posts/{id}/comments/{commentId}")
    public CommonResponse<Void> deleteComment(@PathVariable @Positive Long id, @PathVariable @Positive Long commentId) {
        log.info("[Controller] PortalBoardController.deleteComment request");
        service.deleteComment(id, commentId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 사용자 게시판 컨트롤러. 데이터 흐름: 요청 → 검증 → PortalBoardService → CommonResponse.
 * - 등록·수정은 같은 Service.save(id, request) 를 쓴다. id 가 null 이면 등록, 있으면 수정이다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) @PathVariable + @Positive: 주소의 번호가 1 이상인지 서버에서 확인한다.
 * 2) 등록·수정 공용 메서드: 같은 DTO 를 쓰는 두 기능을 하나의 Service 메서드로 합쳐 중복 검증 코드를 줄인다.
 * ============================================================================
 */
