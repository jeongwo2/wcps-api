package com.ruda.wcp.module.access.usergroup.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminRequests;
import com.ruda.wcp.module.access.usergroup.dto.admin.GroupAdminResponses;
import com.ruda.wcp.module.access.usergroup.service.UserGroupAdminQueryService;
import com.ruda.wcp.module.access.usergroup.service.UserGroupAdminService;
import com.ruda.wcp.module.access.usergroup.service.UserGroupMemberChangeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.controller.UserGroupAdminController
 * 프로그램 목적: 사용자 그룹 관리(UAM_USER_GRP, pages/uom/user-grp.html) REST API (/api/admin/user-groups)
 *  - 바인딩·검증·Service 호출·응답 변환만 한다. 업무 규칙은 UserGroupAdmin*Service·UserGroupMemberChangeService, 오류 변환은 GlobalExceptionHandler.
 * 변경이력: 2026.12.14  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "관리자 - 사용자 그룹 관리(UAM_USER_GRP)")
@RestController // JSON 응답 Controller
@RequestMapping("/api/admin/user-groups")
@Validated // @PathVariable·@RequestParam 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserGroupAdminController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final UserGroupAdminQueryService queryService;
    private final UserGroupAdminService adminService;
    private final UserGroupMemberChangeService memberChangeService;

    @Operation(summary = "그룹 목록 조회(유형별 건수 포함)")
    @GetMapping
    public CommonResponse<GroupAdminResponses.ListResult> getList(@Valid @ModelAttribute GroupAdminRequests.Search condition) {
        return CommonResponse.ok(queryService.getList(condition));
    }

    @Operation(summary = "그룹 코드 사용 가능 여부")
    @GetMapping("/code-availability")
    public CommonResponse<GroupAdminResponses.Availability> checkCode(
            @RequestParam("grp_code") @Pattern(regexp = "^GRP_[A-Z0-9_]{1,26}$") String grpCode) {
        return CommonResponse.ok(queryService.checkCode(grpCode));
    }

    @Operation(summary = "그룹 상세 조회(연결 역할·편입규칙 포함)")
    @GetMapping("/{id}")
    public CommonResponse<GroupAdminResponses.Detail> getDetail(@PathVariable("id") @Positive Long groupId) {
        return CommonResponse.ok(queryService.getDetail(groupId));
    }

    @Operation(summary = "구성원 목록 조회")
    @GetMapping("/{id}/members")
    public CommonResponse<GroupAdminResponses.MemberResult> getMembers(@PathVariable("id") @Positive Long groupId,
            @Valid @ModelAttribute GroupAdminRequests.MemberSearch condition) {
        return CommonResponse.ok(queryService.getMembers(groupId, condition));
    }

    @Operation(summary = "그룹 등록(역할·구성원 포함)")
    @PostMapping
    public ResponseEntity<CommonResponse<GroupAdminResponses.Created>> create(@Valid @RequestBody GroupAdminRequests.Save request) {
        GroupAdminResponses.Created created = adminService.create(request);
        return ResponseEntity.created(URI.create("/api/admin/user-groups/" + created.userGrpId())).body(CommonResponse.ok(created));
    }

    @Operation(summary = "그룹 수정(기본정보·역할·구성원 원스톱 저장)")
    @PutMapping("/{id}")
    public CommonResponse<GroupAdminResponses.Saved> update(@PathVariable("id") @Positive Long groupId,
            @Valid @RequestBody GroupAdminRequests.Save request) {
        return CommonResponse.ok(adminService.update(groupId, request));
    }

    @Operation(summary = "그룹 복사")
    @PostMapping("/{id}/copy")
    public ResponseEntity<CommonResponse<GroupAdminResponses.Created>> copy(@PathVariable("id") @Positive Long groupId,
            @Valid @RequestBody GroupAdminRequests.Copy request) {
        GroupAdminResponses.Created created = adminService.copy(groupId, request);
        return ResponseEntity.created(URI.create("/api/admin/user-groups/" + created.userGrpId())).body(CommonResponse.ok(created));
    }

    @Operation(summary = "퇴사·정지 구성원 일괄 제외")
    @PostMapping("/{id}/members/exclude-inactive")
    public CommonResponse<GroupAdminResponses.ExcludeResult> excludeInactive(@PathVariable("id") @Positive Long groupId,
            @Valid @RequestBody GroupAdminRequests.ExcludeInactive request) {
        return CommonResponse.ok(memberChangeService.excludeInactive(groupId, request));
    }

    @Operation(summary = "편입규칙 미리보기(저장 전)")
    @PostMapping("/sync-preview")
    public CommonResponse<GroupAdminResponses.RulePreview> previewRule(@Valid @RequestBody GroupAdminRequests.SyncPreviewRule request) {
        return CommonResponse.ok(queryService.previewRule(request));
    }

    @Operation(summary = "저장된 규칙 기준 동기화 미리보기")
    @GetMapping("/{id}/sync-preview")
    public CommonResponse<GroupAdminResponses.SyncPreview> previewGroup(@PathVariable("id") @Positive Long groupId,
            @RequestParam(name = "base_date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate baseDate) {
        return CommonResponse.ok(queryService.previewGroup(groupId, baseDate));
    }

    @Operation(summary = "동기화 실행(인사연동 그룹)")
    @PostMapping("/{id}/sync")
    public CommonResponse<GroupAdminResponses.SyncResult> sync(@PathVariable("id") @Positive Long groupId,
            @Valid @RequestBody GroupAdminRequests.SyncRun request) {
        return CommonResponse.ok(memberChangeService.sync(groupId, request));
    }

    @Operation(summary = "삭제 가능 여부 확인")
    @GetMapping("/{id}/delete-check")
    public CommonResponse<GroupAdminResponses.DeleteCheck> deleteCheck(@PathVariable("id") @Positive Long groupId) {
        return CommonResponse.ok(queryService.deleteCheck(groupId));
    }

    @Operation(summary = "그룹 삭제")
    @DeleteMapping("/{id}")
    public CommonResponse<GroupAdminResponses.Deleted> delete(@PathVariable("id") @Positive Long groupId,
            @RequestParam("version") @NotNull Integer version,
            @RequestParam("reason") @NotBlank @Size(max = 200) String reason) {
        return CommonResponse.ok(adminService.delete(groupId, version, reason));
    }

    @Operation(summary = "유효권한 미리보기(역할 합집합)")
    @GetMapping("/{id}/effective-perms")
    public CommonResponse<List<GroupAdminResponses.EffectivePerm>> effectivePerms(@PathVariable("id") @Positive Long groupId,
            @Valid @ModelAttribute GroupAdminRequests.EffectiveSearch condition) {
        return CommonResponse.ok(queryService.getEffectivePerms(groupId, condition));
    }

    @Operation(summary = "변경 이력 조회")
    @GetMapping("/{id}/histories")
    public CommonResponse<PageResponse<GroupAdminResponses.HistoryItem>> histories(@PathVariable("id") @Positive Long groupId,
            @Valid @ModelAttribute GroupAdminRequests.HistorySearch condition) {
        return CommonResponse.ok(queryService.getHistories(groupId, condition));
    }

    @Operation(summary = "그룹 엑셀 다운로드(사유 필수, 개인정보 접근 이력 기록)")
    @PostMapping("/export")
    public ResponseEntity<byte[]> export(@Valid @RequestBody GroupAdminRequests.Export condition, HttpServletRequest request) {
        ExportFile file = queryService.export(condition, WebRequestUtils.getClientIp(request));
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }
}
