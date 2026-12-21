package com.ruda.wcp.module.access.menu.controller;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.access.menu.dto.admin.MenuAdminRequests;
import com.ruda.wcp.module.access.menu.dto.admin.MenuAdminResponses;
import com.ruda.wcp.module.access.menu.service.MenuAdminService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menu.controller.MenuAdminController
 * 프로그램 목적: 메뉴 관리(AMM_MENU_TREE, pages/amm/menu-tree.html) REST API (/api/amm)
 *  - 바인딩·검증·Service 호출·응답 변환만 한다. 기존 /api/access/systems/{sysId}/menus (MenuController) 는 그대로 공존한다.
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 메뉴 관리(AMM_MENU_TREE)")
@RestController // JSON 응답 Controller
@RequestMapping("/api/amm")
@Validated // @PathVariable·@RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class MenuAdminController {

    private final MenuAdminService service;

    @Operation(summary = "메뉴 트리(평면) 조회")
    @GetMapping("/menus/tree")
    public CommonResponse<MenuAdminResponses.TreeResult> getTree(@RequestParam("sys_id") @Positive Long sysId,
            @RequestParam(name = "include_hidden", defaultValue = "true") boolean includeHidden,
            @RequestParam(name = "include_unused", defaultValue = "true") boolean includeUnused) {
        return CommonResponse.ok(service.getTree(sysId, includeHidden, includeUnused));
    }

    @Operation(summary = "메뉴코드 사용 가능 여부")
    @GetMapping("/menus/code-availability")
    public CommonResponse<MenuAdminResponses.Availability> checkCode(@RequestParam("sys_id") @Positive Long sysId,
            @RequestParam("menu_code") @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,19}$") String menuCode) {
        return CommonResponse.ok(service.checkCode(sysId, menuCode));
    }

    @Operation(summary = "메뉴 상세 조회")
    @GetMapping("/menus/{id}")
    public CommonResponse<MenuAdminResponses.Detail> getDetail(@PathVariable("id") @Positive Long menuId) {
        return CommonResponse.ok(service.getDetail(menuId));
    }

    @Operation(summary = "삭제·미사용·이동 영향 건수")
    @GetMapping("/menus/{id}/impact")
    public CommonResponse<MenuAdminResponses.Impact> getImpact(@PathVariable("id") @Positive Long menuId,
            @RequestParam(name = "action", defaultValue = "DELETE") @Pattern(regexp = "^(DELETE|UNUSE|MOVE)$") String action,
            @RequestParam(name = "new_parent_id", required = false) @Positive Long newParentId) {
        return CommonResponse.ok(service.getImpact(menuId, action, newParentId));
    }

    @Operation(summary = "메뉴 변경 이력")
    @GetMapping("/menus/{id}/histories")
    public CommonResponse<PageResponse<MenuAdminResponses.HistoryItem>> getHistories(@PathVariable("id") @Positive Long menuId,
            @Valid @ModelAttribute MenuAdminRequests.HistorySearch condition) {
        return CommonResponse.ok(service.getHistories(menuId, condition));
    }

    @Operation(summary = "메뉴 등록")
    @PostMapping("/menus")
    public ResponseEntity<CommonResponse<MenuAdminResponses.Saved>> create(@Valid @RequestBody MenuAdminRequests.Save request) {
        MenuAdminResponses.Saved saved = service.create(request);
        return ResponseEntity.created(URI.create("/api/amm/menus/" + saved.id())).body(CommonResponse.ok(saved));
    }

    @Operation(summary = "메뉴 수정·상위 이동(하위 포함 재채번)")
    @PutMapping("/menus/{id}")
    public CommonResponse<MenuAdminResponses.Saved> update(@PathVariable("id") @Positive Long menuId,
            @Valid @RequestBody MenuAdminRequests.Save request) {
        return CommonResponse.ok(service.update(menuId, request));
    }

    @Operation(summary = "형제 메뉴 순서 일괄 저장")
    @PatchMapping("/menus/sort")
    public CommonResponse<MenuAdminResponses.SortResult> sort(@Valid @RequestBody MenuAdminRequests.Sort request) {
        return CommonResponse.ok(service.sort(request));
    }

    @Operation(summary = "메뉴 삭제(권한·즐겨찾기·프로그램 연결 함께 삭제)")
    @DeleteMapping("/menus/{id}")
    public CommonResponse<MenuAdminResponses.Deleted> delete(@PathVariable("id") @Positive Long menuId,
            @RequestParam("version") @NotNull Integer version,
            @RequestParam("reason") @NotBlank @Size(max = 200) String reason) {
        return CommonResponse.ok(service.delete(menuId, version, reason));
    }

    @Operation(summary = "연결할 화면 프로그램 목록")
    @GetMapping("/programs")
    public CommonResponse<PageResponse<MenuAdminResponses.ProgramItem>> getPrograms(
            @Valid @ModelAttribute MenuAdminRequests.ProgramSearch condition) {
        return CommonResponse.ok(service.getPrograms(condition));
    }
}
