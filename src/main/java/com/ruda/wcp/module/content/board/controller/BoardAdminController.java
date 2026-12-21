package com.ruda.wcp.module.content.board.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.content.board.dto.BoardAdminRequests;
import com.ruda.wcp.module.content.board.dto.BoardAdminResponses;
import com.ruda.wcp.module.content.board.service.BoardAdminService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.controller.BoardAdminController
 * 프로그램 목적: 게시판 관리(CSM_BRD_MGT) [게시판 설정] REST 진입점(/api/admin/boards). 검증과 Service 호출·공통 응답 변환만 한다.
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 게시판 설정(CSM_BRD_MGT)")
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin/boards")
@Validated // @PathVariable·@RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class BoardAdminController {

    private final BoardAdminService service;

    @Operation(summary = "게시판 목록")
    @GetMapping
    public CommonResponse<PageResponse<BoardAdminResponses.BoardRow>> getBoards(@Valid @ModelAttribute BoardAdminRequests.BoardSearch condition) {
        return CommonResponse.ok(service.getBoards(condition));
    }

    @Operation(summary = "게시판 등록(권한 포함)")
    @PostMapping
    public ResponseEntity<CommonResponse<BoardAdminResponses.SaveResult>> create(@Valid @RequestBody BoardAdminRequests.BoardSave request) {
        BoardAdminResponses.SaveResult result = service.createBoard(request);
        return ResponseEntity.created(URI.create("/api/admin/boards/" + result.id())).body(CommonResponse.ok(result));
    }

    @Operation(summary = "게시판 코드 사용 가능 여부")
    @GetMapping("/check-code")
    public CommonResponse<BoardAdminResponses.CodeCheck> checkCode(@RequestParam @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,29}$") String code) {
        return CommonResponse.ok(service.checkCode(code));
    }

    @Operation(summary = "게시판 순서 저장(전체 성공 또는 전체 취소)")
    @PatchMapping("/sort")
    public CommonResponse<BoardAdminResponses.CountResult> saveSort(@Valid @RequestBody BoardAdminRequests.SortSave request) {
        return CommonResponse.ok(service.saveSort(request));
    }

    @Operation(summary = "게시판 설정 상세")
    @GetMapping("/{boardId}")
    public CommonResponse<BoardAdminResponses.BoardDetail> getBoard(@PathVariable @Positive Long boardId) {
        return CommonResponse.ok(service.getBoard(boardId));
    }

    @Operation(summary = "게시판 수정(version 필수, 권한 함께 교체)")
    @PutMapping("/{boardId}")
    public CommonResponse<BoardAdminResponses.SaveResult> update(@PathVariable @Positive Long boardId,
            @Valid @RequestBody BoardAdminRequests.BoardSave request) {
        return CommonResponse.ok(service.updateBoard(boardId, request));
    }

    @Operation(summary = "게시판 권한 목록")
    @GetMapping("/{boardId}/authors")
    public CommonResponse<List<BoardAdminResponses.AuthorRow>> getAuthors(@PathVariable @Positive Long boardId) {
        return CommonResponse.ok(service.getAuthors(boardId));
    }

    @Operation(summary = "게시판 권한 일괄 교체")
    @PutMapping("/{boardId}/authors")
    public CommonResponse<BoardAdminResponses.AuthorsResult> saveAuthors(@PathVariable @Positive Long boardId,
            @Valid @RequestBody BoardAdminRequests.AuthorsSave request) {
        return CommonResponse.ok(service.saveAuthors(boardId, request));
    }

    @Operation(summary = "게시판 변경 이력")
    @GetMapping("/{boardId}/histories")
    public CommonResponse<PageResponse<BoardAdminResponses.HistoryItem>> getHistories(@PathVariable @Positive Long boardId,
            @Valid @ModelAttribute PageCondition condition) {
        return CommonResponse.ok(service.getHistories(boardId, condition));
    }
}

/* ============================================================================
 * [코드 리뷰] 얇은 Controller: 입력 검증 → Service → 공통 응답. 상태 변경(POST/PUT/PATCH)은 CSRF 토큰 필수(전역 설정).
 * [초보자 핵심 개념 2가지]
 * 1) 고정 경로 우선: /check-code, /sort 같은 고정 경로는 /{boardId} 패턴보다 먼저 매칭된다.
 * 2) 권한은 Service: 관리자 확인은 Service 첫 줄에서 서버가 한다(화면 버튼 숨김만으로는 부족).
 * ============================================================================
 */
