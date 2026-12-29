package com.ruda.wcp.module.access.menuauth.controller;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.access.menuauth.dto.MenuAuthRequests;
import com.ruda.wcp.module.access.menuauth.dto.MenuAuthResponses;
import com.ruda.wcp.module.access.menuauth.service.MenuAuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menuauth.controller.MenuAuthController
 * 프로그램 목적: 메뉴권한 관리(AMM_MENU_AUTH) REST 진입점. 검증(@Valid)과 Service 호출·공통 응답 변환만 한다(업무 로직 없음).
 *  - 경로: /api/admin (context-path /wcps). 권한 판단은 Service 의 AdministratorChecker, 오류 변환은 GlobalExceptionHandler.
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 메뉴권한 관리(AMM_MENU_AUTH)")
@RestController // JSON 응답 Controller
@RequestMapping("/api")
@Validated // @PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class MenuAuthController {

    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final MenuAuthService service;

    @Operation(summary = "메뉴권한 대상 역할 목록(메뉴 수·보유자 수)")
    @GetMapping("/admin/menu-auth/roles")
    public CommonResponse<MenuAuthResponses.RoleList> searchRoles(@Valid @ModelAttribute MenuAuthRequests.RoleSearch condition) {
        return CommonResponse.ok(service.searchRoles(condition));
    }

    @Operation(summary = "시스템 메뉴 트리(지원 행위 포함)")
    @GetMapping("/admin/systems/{sysId}/menu-tree")
    public CommonResponse<List<MenuAuthResponses.MenuNode>> getMenuTree(@PathVariable @Positive Long sysId) {
        return CommonResponse.ok(service.getMenuTree(sysId));
    }

    @Operation(summary = "역할 메뉴 권한 매트릭스 조회")
    /** 역할 관리의 권한설정 > 메뉴 권한에서 선택한 역할의 메뉴 권한과 저장 버전을 조회한다. */
    @GetMapping({"/admin/roles/{roleId}/matrix", "/amm/roles/{roleId}/matrix"})
    public CommonResponse<MenuAuthResponses.Matrix> getMatrix(@PathVariable @Positive Long roleId) {
        return CommonResponse.ok(service.getMatrix(roleId));
    }

    @Operation(summary = "역할 메뉴 권한 매트릭스 저장(변경분)")
    @PutMapping("/admin/roles/{roleId}/matrix")
    public CommonResponse<MenuAuthResponses.SaveResult> saveMatrix(@PathVariable @Positive Long roleId,
            @Valid @RequestBody MenuAuthRequests.Save request) {
        return CommonResponse.ok(service.saveMatrix(roleId, request));
    }

    @PostMapping("/amm/roles/{roleId}/matrix")
    public CommonResponse<MenuAuthResponses.SaveResult> saveAdminMatrix(@PathVariable @Positive Long roleId,
            @Valid @RequestBody MenuAuthRequests.Save request) {
        return CommonResponse.ok(service.saveMatrix(roleId, request));
    }

    @Operation(summary = "역할 메뉴 권한 전체초기화")
    @PostMapping("/admin/roles/{roleId}/matrix/reset")
    public CommonResponse<MenuAuthResponses.ResetResult> resetMatrix(@PathVariable @Positive Long roleId,
            @Valid @RequestBody MenuAuthRequests.Reset request) {
        return CommonResponse.ok(service.resetMatrix(roleId, request));
    }

    @Operation(summary = "역할 보유자 명단(마스킹, 접근 이력 기록)")
    @GetMapping({"/admin/roles/{roleId}/holders", "/amm/roles/{roleId}/users"})
    public CommonResponse<MenuAuthResponses.HolderList> getHolders(@PathVariable @Positive Long roleId,
            @Valid @ModelAttribute MenuAuthRequests.HolderSearch condition, HttpServletRequest httpRequest) {
        return CommonResponse.ok(service.getHolders(roleId, condition, WebRequestUtils.getClientIp(httpRequest)));
    }

    @Operation(summary = "역할 매트릭스 변경이력")
    @GetMapping({"/admin/roles/{roleId}/matrix/history", "/amm/roles/{roleId}/histories"})
    public CommonResponse<MenuAuthResponses.HistoryList> getHistory(@PathVariable @Positive Long roleId,
            @Valid @ModelAttribute MenuAuthRequests.HistorySearch condition) {
        return CommonResponse.ok(service.getHistory(roleId, condition));
    }

    @Operation(summary = "역할 매트릭스 엑셀 다운로드")
    @GetMapping("/admin/roles/{roleId}/matrix/excel")
    public ResponseEntity<byte[]> exportMatrix(@PathVariable @Positive Long roleId) {
        return download(service.exportMatrix(roleId));
    }

    @PostMapping("/amm/roles/{roleId}/matrix/export")
    public ResponseEntity<byte[]> exportAdminMatrix(@PathVariable @Positive Long roleId,
            @Valid @RequestBody ExportReason request, HttpServletRequest httpRequest) {
        return download(service.exportMatrix(roleId, request.reason(), WebRequestUtils.getClientIp(httpRequest)));
    }

    public record ExportReason(@com.fasterxml.jackson.annotation.JsonAlias("change_reason")
            @NotBlank @Size(min = 5, max = 200) String reason) {}

    private ResponseEntity<byte[]> download(ExportFile file) {
        return ResponseEntity.ok().contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    @Operation(summary = "사용자 실효 권한 시뮬레이션(저장 없음)")
    @PostMapping("/admin/users/{userId}/effective-authorities/simulate")
    public CommonResponse<MenuAuthResponses.Simulation> simulate(@PathVariable @Positive Long userId,
            @Valid @RequestBody MenuAuthRequests.Simulate request) {
        return CommonResponse.ok(service.simulate(userId, request));
    }
}

/* ============================================================================
 * [코드 리뷰] 얇은 Controller: 입력 검증 → Service → 공통 응답. 상태 변경(PUT/POST)은 CSRF 토큰 필수(전역 설정).
 * [초보자 핵심 개념 2가지]
 * 1) 고정 경로 우선 매칭: /menu-auth/roles 같은 고정 경로는 /{roleId} 패턴과 충돌하지 않게 분리해 두었다.
 * 2) Controller 는 얇게: 규칙은 Service 에만 두어 같은 규칙을 한 곳에서 지킨다.
 * ============================================================================
 */
