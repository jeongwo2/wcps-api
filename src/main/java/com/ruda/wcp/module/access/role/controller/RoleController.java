package com.ruda.wcp.module.access.role.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.module.access.role.dto.request.MenuPermissionSaveRequest;
import com.ruda.wcp.module.access.role.dto.request.RoleDeleteRequest;
import com.ruda.wcp.module.access.role.dto.request.RoleSaveRequest;
import com.ruda.wcp.module.access.role.dto.request.RoleSearchRequest;
import com.ruda.wcp.module.access.role.dto.response.RoleDetailResponse;
import com.ruda.wcp.module.access.role.dto.response.RoleOptionResponse;
import com.ruda.wcp.module.access.role.dto.response.RoleResponse;
import com.ruda.wcp.module.access.role.service.RoleService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.role.controller.RoleController
 * 프로그램 목적: 권한그룹 관리 화면(AMM_ROLE_MGT)의 REST API(/api/access/roles) 요청을 검증해 RoleService 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 관리자 인가·기본 권한그룹 보호 등 업무 규칙은 Service 가 판단한다.
 *  - 사용처    : 권한그룹 관리·메뉴 권한 설정 화면 (목록·선택 목록·상세·등록·수정·일괄 삭제·메뉴 권한 저장)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Tag(name = "권한그룹 관리")
@Slf4j
@RestController
@RequestMapping({ "/api/access/roles", "/api/amm/roles" })
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    /**
     * 메소드명 : getRoles
     * 하는 일  : GET /api/access/roles 요청을 받아 roleService.getRoles 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - List<RoleResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/roles 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 목록 조회")
    @GetMapping
    public CommonResponse<List<RoleResponse>> getRoles(@Valid @ModelAttribute RoleSearchRequest condition) {
        log.info("[Controller] RoleController.getRoles request");
        return CommonResponse.ok(roleService.getRoles(condition));
    }

    /**
     * 메소드명 : getRoleOptions
     * 하는 일  : GET /api/access/roles/options 요청을 받아 roleService.getRoleOptions 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - List<RoleOptionResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/roles/options 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 선택 목록 조회(사용 중인 권한그룹)")
    @GetMapping("/options") // 고정 경로가 /{authorGrpId} 보다 우선 매칭된다
    public CommonResponse<List<RoleOptionResponse>> getRoleOptions() {
        log.info("[Controller] RoleController.getRoleOptions request");
        return CommonResponse.ok(roleService.getRoleOptions());
    }

    @Operation(summary = "권한그룹 코드 사용 가능 여부")
    @GetMapping("/code-availability")
    public CommonResponse<AvailabilityResponse> checkRoleCode(
            @RequestParam @NotBlank @Size(max = 20) @UpperSnakeCode String code) {
        log.info("[Controller] RoleController.checkRoleCode request");
        return CommonResponse.ok(roleService.isRoleCodeAvailable(code));
    }

    /**
     * 메소드명 : getRole
     * 하는 일  : GET /api/access/roles/{authorGrpId} 요청을 받아 roleService.getRole 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param authorGrpId 경로 변수
     * @return 공통 응답(CommonResponse) - RoleDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/roles/{authorGrpId} 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 및 메뉴 권한 상세 조회")
    @GetMapping("/{authorGrpId}")
    public CommonResponse<RoleDetailResponse> getRole(@PathVariable @Positive Long authorGrpId) {
        log.info("[Controller] RoleController.getRole request");
        return CommonResponse.ok(roleService.getRole(authorGrpId));
    }

    /**
     * 메소드명 : createRole
     * 하는 일  : POST /api/access/roles 요청을 받아 roleService.createRole 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - RoleResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/access/roles 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<RoleResponse> createRole(@Valid @RequestBody RoleSaveRequest request) {
        log.info("[Controller] RoleController.createRole request");
        return CommonResponse.ok(roleService.createRole(request));
    }

    /**
     * 메소드명 : updateRole
     * 하는 일  : PUT /api/access/roles/{authorGrpId} 요청을 받아 roleService.updateRole 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param authorGrpId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - RoleResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/access/roles/{authorGrpId} 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 수정")
    @PutMapping("/{authorGrpId}")
    public CommonResponse<RoleResponse> updateRole(
            @PathVariable @Positive Long authorGrpId,
            @Valid @RequestBody RoleSaveRequest request) {
        log.info("[Controller] RoleController.updateRole request");
        return CommonResponse.ok(roleService.updateRole(authorGrpId, request));
    }

    /**
     * 메소드명 : deleteRoles
     * 하는 일  : DELETE /api/access/roles 요청을 받아 roleService.deleteRoles 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/access/roles 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 일괄 삭제")
    @DeleteMapping
    public CommonResponse<Void> deleteRoles(@Valid @RequestBody RoleDeleteRequest request) {
        log.info("[Controller] RoleController.deleteRoles request");
        roleService.deleteRoles(request.getAuthorGrpIds());
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : saveMenuPermissions
     * 하는 일  : PUT /api/access/roles/{authorGrpId}/menu-permissions 요청을 받아 roleService.saveMenuPermissions 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param authorGrpId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/access/roles/{authorGrpId}/menu-permissions 호출
     * </pre>
     */
    @Operation(summary = "권한그룹의 데이터 범위 및 메뉴 권한 일괄 저장")
    @PutMapping("/{authorGrpId}/menu-permissions")
    public CommonResponse<Void> saveMenuPermissions(
            @PathVariable @Positive Long authorGrpId,
            @Valid @RequestBody MenuPermissionSaveRequest request) {
        log.info("[Controller] RoleController.saveMenuPermissions request");
        roleService.saveMenuPermissions(authorGrpId, request);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 권한그룹 REST 컨트롤러. 데이터 흐름: 요청 → 검증 → RoleService → CommonResponse.
 * - 목록 검색은 @ModelAttribute, 등록·수정·삭제는 JSON 본문 DTO 로 받아 PK·감사 컬럼을 요청에서 받지 않는다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) DTO 로만 입력 받기: 모델이나 Map 을 직접 바인딩하면 허용하지 않은 필드가 바뀔 수 있다(과다 할당).
 * 2) 고정 경로 우선 매칭: /options 는 /{authorGrpId} 보다 먼저 선택된다.
 * ============================================================================
 */
