package com.ruda.wcp.module.access.menu.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.SaveResponse;
import com.ruda.wcp.global.response.AvailabilityResponse;
import com.ruda.wcp.module.access.menu.dto.request.MenuBaseRequest;
import com.ruda.wcp.module.access.menu.dto.request.MenuReorderRequest;
import com.ruda.wcp.module.access.menu.dto.request.MenuUpdateRequest;
import com.ruda.wcp.module.access.menu.dto.response.MenuDetailResponse;
import com.ruda.wcp.module.access.menu.dto.response.MenuDeleteCheckResponse;
import com.ruda.wcp.module.access.menu.dto.response.MenuNextIdResponse;
import com.ruda.wcp.module.access.menu.dto.response.MenuTreeResponse;
import com.ruda.wcp.module.access.menu.service.MenuService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.menu.controller.MenuController
 * 프로그램 목적: 메뉴 관리 화면(AMM_MENU_TREE)의 REST API(/api/access/systems/{sysId}/menus) 요청을 검증해 MenuService 로 전달한다.
 *  - 책임      : 요청 검증(@Valid·@Positive·@Size)과 응답 변환만 한다. 관리자 인가·업무 규칙은 Service 가 판단한다.
 *  - 사용처    : 메뉴 트리 관리 화면 (조회·등록·수정·순서 변경·삭제)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Tag(name = "메뉴 관리")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/access/systems/{sysId}/menus")
@org.springframework.validation.annotation.Validated
@RequiredArgsConstructor // final 필드 생성자 주입
public class MenuController {

    private final MenuService menuService;

    @Operation(summary = "메뉴코드 중복확인")
    @GetMapping("/code-availability")
    public CommonResponse<AvailabilityResponse> isMenuCodeAvailable(@PathVariable @Positive Long sysId,
            @RequestParam @NotBlank @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,19}$") String code) {
        return CommonResponse.ok(menuService.isMenuCodeAvailable(sysId, code));
    }

    @Operation(summary = "다음 메뉴 ID 미리보기 (등록 시 다시 채번)")
    @GetMapping("/next-id")
    public CommonResponse<MenuNextIdResponse> getNextMenuId(@PathVariable @Positive Long sysId,
            @RequestParam(required = false) @Positive Long parentMenuId) {
        return CommonResponse.ok(menuService.getNextMenuId(sysId, parentMenuId));
    }

    /**
     * 메소드명 : getMenuTree
     * 하는 일  : GET /api/access/systems/{sysId}/menus 요청을 받아 menuService.getMenuTree 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @param keyword 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<MenuTreeResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/systems/{sysId}/menus 호출
     * </pre>
     */
    @Operation(summary = "메뉴 트리 조회 (keyword: 메뉴명·코드·URL, 상위 경로 포함)")
    @GetMapping
    public CommonResponse<List<MenuTreeResponse>> getMenuTree(@PathVariable @Positive Long sysId,
            @RequestParam(required = false) @Size(max = 100) String keyword) {
        log.info("[Controller] MenuController.getMenuTree request");
        return CommonResponse.ok(menuService.getMenuTree(sysId, keyword));
    }

    /**
     * 메소드명 : getMenu
     * 하는 일  : GET /api/access/systems/{sysId}/menus/{menuId} 요청을 받아 menuService.getMenu 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @param menuId 경로 변수
     * @return 공통 응답(CommonResponse) - MenuDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/systems/{sysId}/menus/{menuId} 호출
     * </pre>
     */
    @Operation(summary = "메뉴 상세 조회")
    @GetMapping("/{menuId}")
    public CommonResponse<MenuDetailResponse> getMenu(@PathVariable @Positive Long sysId, @PathVariable @Positive Long menuId) {
        log.info("[Controller] MenuController.getMenu request");
        return CommonResponse.ok(menuService.getMenu(sysId, menuId));
    }

    @Operation(summary = "메뉴 삭제 사전 확인 (하위·권한·즐겨찾기·프로그램 연결 건수)")
    @GetMapping("/{menuId}/delete-check")
    public CommonResponse<MenuDeleteCheckResponse> getDeleteCheck(@PathVariable @Positive Long sysId,
            @PathVariable @Positive Long menuId) {
        return CommonResponse.ok(menuService.getDeleteCheck(sysId, menuId));
    }

    /**
     * 메소드명 : createMenu
     * 하는 일  : POST /api/access/systems/{sysId}/menus 요청을 받아 menuService.createMenu 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/access/systems/{sysId}/menus 호출
     * </pre>
     */
    @Operation(summary = "메뉴 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // 201 Created
    public CommonResponse<SaveResponse> createMenu(@PathVariable @Positive Long sysId,
            @Valid @RequestBody MenuBaseRequest request) {
        log.info("[Controller] MenuController.createMenu request");
        return CommonResponse.ok(menuService.createMenu(sysId, request));
    }

    /**
     * 메소드명 : updateMenu
     * 하는 일  : PUT /api/access/systems/{sysId}/menus/{menuId} 요청을 받아 menuService.updateMenu 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @param menuId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/access/systems/{sysId}/menus/{menuId} 호출
     * </pre>
     */
    @Operation(summary = "메뉴 수정 (version 으로 동시 수정 확인)")
    @PutMapping("/{menuId}")
    public CommonResponse<SaveResponse> updateMenu(@PathVariable @Positive Long sysId, @PathVariable @Positive Long menuId,
            @Valid @RequestBody MenuUpdateRequest request) {
        log.info("[Controller] MenuController.updateMenu request");
        return CommonResponse.ok(menuService.updateMenu(sysId, menuId, request));
    }

    /**
     * 메소드명 : reorderMenus
     * 하는 일  : PATCH /api/access/systems/{sysId}/menus/reorder 요청을 받아 menuService.reorderMenus 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/access/systems/{sysId}/menus/reorder 호출
     * </pre>
     */
    @Operation(summary = "같은 상위 메뉴의 순서 변경")
    @PatchMapping("/reorder") // 고정 경로라 /{menuId} 와 겹치지 않는다 (PATCH /{menuId} 없음)
    public CommonResponse<Void> reorderMenus(@PathVariable @Positive Long sysId, @Valid @RequestBody MenuReorderRequest request) {
        log.info("[Controller] MenuController.reorderMenus request");
        menuService.reorderMenus(sysId, request);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : deleteMenu
     * 하는 일  : DELETE /api/access/systems/{sysId}/menus/{menuId} 요청을 받아 menuService.deleteMenu 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @param menuId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/access/systems/{sysId}/menus/{menuId} 호출
     * </pre>
     */
    @Operation(summary = "메뉴 삭제 (하위·권한·프로그램 연결 시 거부)")
    @DeleteMapping("/{menuId}")
    public CommonResponse<Void> deleteMenu(@PathVariable @Positive Long sysId, @PathVariable @Positive Long menuId) {
        log.info("[Controller] MenuController.deleteMenu request");
        menuService.deleteMenu(sysId, menuId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 메뉴 REST 컨트롤러. 데이터 흐름: 요청 → 경로·본문 검증 → MenuService → CommonResponse.
 * - 수정은 version 으로 동시 수정을 확인한다. 순서 변경(/reorder)은 고정 경로라 /{menuId} 와 겹치지 않는다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 고정 경로 우선 매칭: /reorder 처럼 문자열 경로는 /{menuId} 같은 변수 경로보다 먼저 선택된다.
 * 2) @ResponseStatus(CREATED): 등록 성공을 200 이 아닌 201 로 알려 REST 규칙을 따른다.
 * ============================================================================
 */
