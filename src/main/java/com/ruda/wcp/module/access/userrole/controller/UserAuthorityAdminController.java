package com.ruda.wcp.module.access.userrole.controller;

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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.access.userrole.dto.admin.UserAuthAdminRequests;
import com.ruda.wcp.module.access.userrole.dto.admin.UserAuthAdminResponses;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityHistorySearchRequest;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthorityHistoryResponse;
import com.ruda.wcp.module.access.userrole.service.UserAuthorityAdminService;
import com.ruda.wcp.module.access.userrole.service.UserAuthorityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.userrole.controller.UserAuthorityAdminController
 * 프로그램 목적: 권한별 사용자 관리(AMM_MAP_USR, pages/amm/map-usr.html) REST API (/api/admin)
 *  - 바인딩·검증·Service 호출·응답 변환만 한다. 기존 /api/access/users/... (UserAuthorityController)는 그대로 공존한다.
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 권한별 사용자 관리(AMM_MAP_USR)")
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin")
@Validated // @PathVariable·@RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserAuthorityAdminController {

    private static final MediaType XLSX = MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final UserAuthorityAdminService service;
    private final UserAuthorityService userAuthorityService;

    @Operation(summary = "사용자 목록(만료임박·회수필요 배지 포함)")
    @GetMapping("/users")
    public CommonResponse<UserAuthAdminResponses.UserList> searchUsers(@Valid @ModelAttribute UserAuthAdminRequests.UserSearch condition) {
        return CommonResponse.ok(service.searchUsers(condition));
    }

    @Operation(summary = "사용자 개인 예외 + 그룹 상속 권한 상세")
    @GetMapping("/users/{userId}/authorities")
    public CommonResponse<UserAuthAdminResponses.Detail> getAuthorities(@PathVariable @Positive Long userId,
            @RequestParam(name = "sys_id", required = false) @Positive Long sysId) {
        return CommonResponse.ok(service.getAuthorities(userId, sysId));
    }

    @Operation(summary = "예외역할 추가 팝업용 시스템 역할 목록(그룹 보유 잠금 표시)")
    @GetMapping("/systems/{sysId}/role-groups")
    public CommonResponse<List<UserAuthAdminResponses.RoleOption>> getRoleOptions(@PathVariable @Positive Long sysId,
            @RequestParam("user_id") @Positive Long userId) {
        return CommonResponse.ok(service.getRoleOptions(sysId, userId));
    }

    @Operation(summary = "개인 예외 일괄 저장(회수 → 연장 → 추가 순 처리)")
    @PutMapping("/users/{userId}/authorities")
    public CommonResponse<UserAuthAdminResponses.SaveResult> save(@PathVariable @Positive Long userId,
            @Valid @RequestBody UserAuthAdminRequests.Save request) {
        return CommonResponse.ok(service.saveAuthorities(userId, request));
    }

    @Operation(summary = "개인 예외 일괄회수(전체 시스템 또는 선택 시스템)")
    @PostMapping("/users/{userId}/authorities/revoke-all")
    public CommonResponse<UserAuthAdminResponses.RevokeAllResult> revokeAll(@PathVariable @Positive Long userId,
            @Valid @RequestBody UserAuthAdminRequests.RevokeAll request) {
        return CommonResponse.ok(service.revokeAll(userId, request));
    }

    @Operation(summary = "타 직원 권한복사(대상자별 성공/중복/만료초과/실패)")
    @PostMapping("/user-authority-copies")
    public CommonResponse<UserAuthAdminResponses.CopyResult> copy(@Valid @RequestBody UserAuthAdminRequests.Copy request) {
        return CommonResponse.ok(service.copyAuthorities(request));
    }

    @Operation(summary = "최종 실효 권한 검증(기준일)")
    @GetMapping("/users/{userId}/effective-authorities")
    public CommonResponse<UserAuthAdminResponses.Effective> getEffective(@PathVariable @Positive Long userId,
            @Valid @ModelAttribute UserAuthAdminRequests.EffectiveSearch condition) {
        return CommonResponse.ok(service.getEffective(userId, condition));
    }

    @Operation(summary = "권한 변경 이력(기존 이력 조회 재사용)")
    @GetMapping("/users/{userId}/authority-history")
    public CommonResponse<PageResponse<UserAuthorityHistoryResponse>> getHistory(@PathVariable @Positive Long userId,
            @Valid @ModelAttribute UserAuthorityHistorySearchRequest condition) {
        return CommonResponse.ok(userAuthorityService.getHistory(userId, condition));
    }

    @Operation(summary = "사용자 권한 엑셀(사유 필수, 개인정보 접근 이력 기록)")
    @PostMapping("/users/authorities/export")
    public ResponseEntity<byte[]> export(@Valid @RequestBody UserAuthAdminRequests.Export request, HttpServletRequest httpRequest) {
        ExportFile file = service.export(request, WebRequestUtils.getClientIp(httpRequest));
        return ResponseEntity.ok().contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }
}
