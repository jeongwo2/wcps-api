package com.ruda.wcp.module.access.usergroup.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.access.usergroup.dto.request.AuthGroupLinkRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.AuthGroupSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.GroupMemberSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.MemberAddRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.MemberCandidateSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupBulkEndRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupCreateRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupSearchRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupStatusRequest;
import com.ruda.wcp.module.access.usergroup.dto.request.UserGroupUpdateRequest;
import com.ruda.wcp.module.access.usergroup.dto.response.AuthGroupCandidateResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.MemberAddResultResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.MemberCandidateResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.UserGroupAuthResponse;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.module.access.usergroup.dto.response.UserGroupMemberResponse;
import com.ruda.wcp.module.access.usergroup.dto.response.UserGroupResponse;
import com.ruda.wcp.module.access.usergroup.service.UserGroupService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.controller.UserGroupController
 * 프로그램 목적: 사용자그룹 관리 화면 요청을 받아 Service 에 넘기고 공통 응답(JSON)으로 돌려준다.
 *  - 업무 설명: 실제 URL = /wcps(context-path) + /api/user-groups
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 그룹 CRUD·상태  2) 구성원 후보·목록·추가·종료  3) 권한그룹 후보·연계·연계종료  4) 엑셀
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 * 원칙: 업무 로직·try-catch 없음. 입력 검증은 @Valid, 오류 응답은 GlobalExceptionHandler, 인가는 Service 의 AdministratorChecker.
 *       변경이력 조회(/{id}/histories)는 이력 테이블 미생성(승인 범위)으로 제공하지 않는다.
 */
@Tag(name = "사용자그룹 관리")
@Slf4j
@RestController
@RequestMapping("/api/user-groups")
@Validated
@RequiredArgsConstructor
public class UserGroupController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final UserGroupService userGroupService;

    // ------------------------------------------------------------- 그룹
    @Operation(summary = "그룹 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<UserGroupResponse>> getGroups(
            @Valid @ModelAttribute UserGroupSearchRequest condition) {
        log.info("[Controller] UserGroupController.getGroups request");
        return CommonResponse.ok(userGroupService.searchGroups(condition));
    }

    /**
     * 메소드명 : exportGroups
     * 하는 일  : GET /api/user-groups/export 요청을 받아 userGroupService.exportGroups 를 호출해 결과를 파일 다운로드 응답으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 파일 다운로드 응답
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/user-groups/export 호출
     * </pre>
     */
    @Operation(summary = "그룹 목록 엑셀 다운로드")
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportGroups(@Valid @ModelAttribute UserGroupSearchRequest condition) {
        log.info("[Controller] UserGroupController.exportGroups request");
        ExportFile file = userGroupService.exportGroups(condition);
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    /**
     * 메소드명 : getGroup
     * 하는 일  : GET /api/user-groups/{groupId} 요청을 받아 userGroupService.getGroup 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @return 공통 응답(CommonResponse) - UserGroupResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/user-groups/{groupId} 호출
     * </pre>
     */
    @Operation(summary = "그룹 상세 조회")
    @GetMapping("/{groupId}")
    public CommonResponse<UserGroupResponse> getGroup(@PathVariable @Positive Long groupId) {
        log.info("[Controller] UserGroupController.getGroup request");
        return CommonResponse.ok(userGroupService.getGroup(groupId));
    }

    /**
     * 메소드명 : createGroup
     * 하는 일  : POST /api/user-groups 요청을 받아 userGroupService.createGroup 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - UserGroupResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/user-groups 호출
     * </pre>
     */
    @Operation(summary = "그룹 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<UserGroupResponse> createGroup(@Valid @RequestBody UserGroupCreateRequest request) {
        log.info("[Controller] UserGroupController.createGroup request");
        return CommonResponse.ok(userGroupService.createGroup(request));
    }

    /**
     * 메소드명 : updateGroup
     * 하는 일  : PUT /api/user-groups/{groupId} 요청을 받아 userGroupService.updateGroup 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - UserGroupResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/user-groups/{groupId} 호출
     * </pre>
     */
    @Operation(summary = "그룹 수정 (version 으로 동시 수정 확인)")
    @PutMapping("/{groupId}")
    public CommonResponse<UserGroupResponse> updateGroup(@PathVariable @Positive Long groupId,
            @Valid @RequestBody UserGroupUpdateRequest request) {
        log.info("[Controller] UserGroupController.updateGroup request");
        return CommonResponse.ok(userGroupService.updateGroup(groupId, request));
    }

    /**
     * 메소드명 : changeStatus
     * 하는 일  : PATCH /api/user-groups/{groupId}/status 요청을 받아 userGroupService.changeStatus 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - UserGroupResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/user-groups/{groupId}/status 호출
     * </pre>
     */
    @Operation(summary = "그룹 사용여부 변경 (사용중지/재개)")
    @PatchMapping("/{groupId}/status")
    public CommonResponse<UserGroupResponse> changeStatus(@PathVariable @Positive Long groupId,
            @Valid @RequestBody UserGroupStatusRequest request) {
        log.info("[Controller] UserGroupController.changeStatus request");
        return CommonResponse.ok(userGroupService.changeStatus(groupId, request));
    }

    // ------------------------------------------------------------- 구성원
    @Operation(summary = "구성원 후보 조회 (조직·직급·직책·키워드)")
    @GetMapping("/{groupId}/member-candidates")
    public CommonResponse<PageResponse<MemberCandidateResponse>> getMemberCandidates(
            @PathVariable @Positive Long groupId,
            @Valid @ModelAttribute MemberCandidateSearchRequest condition) {
        log.info("[Controller] UserGroupController.getMemberCandidates request");
        return CommonResponse.ok(userGroupService.searchMemberCandidates(groupId, condition));
    }

    /**
     * 메소드명 : getMembers
     * 하는 일  : GET /api/user-groups/{groupId}/members 요청을 받아 userGroupService.searchMembers 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<UserGroupMemberResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/user-groups/{groupId}/members 호출
     * </pre>
     */
    @Operation(summary = "그룹 구성원 조회")
    @GetMapping("/{groupId}/members")
    public CommonResponse<PageResponse<UserGroupMemberResponse>> getMembers(@PathVariable @Positive Long groupId,
            @Valid @ModelAttribute GroupMemberSearchRequest condition) {
        log.info("[Controller] UserGroupController.getMembers request");
        return CommonResponse.ok(userGroupService.searchMembers(groupId, condition));
    }

    /**
     * 메소드명 : addMembers
     * 하는 일  : POST /api/user-groups/{groupId}/members 요청을 받아 userGroupService.addMembers 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - MemberAddResultResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/user-groups/{groupId}/members 호출
     * </pre>
     */
    @Operation(summary = "구성원 일괄 추가")
    @PostMapping("/{groupId}/members")
    public CommonResponse<MemberAddResultResponse> addMembers(@PathVariable @Positive Long groupId,
            @Valid @RequestBody MemberAddRequest request) {
        log.info("[Controller] UserGroupController.addMembers request");
        return CommonResponse.ok(userGroupService.addMembers(groupId, request));
    }

    /**
     * 메소드명 : endMembers
     * 하는 일  : PATCH /api/user-groups/{groupId}/members/end 요청을 받아 userGroupService.endMembers 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Integer
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/user-groups/{groupId}/members/end 호출
     * </pre>
     */
    @Operation(summary = "구성원 일괄 제외 (멤버십 종료)")
    @PatchMapping("/{groupId}/members/end")
    public CommonResponse<Integer> endMembers(@PathVariable @Positive Long groupId,
            @Valid @RequestBody UserGroupBulkEndRequest request) {
        log.info("[Controller] UserGroupController.endMembers request");
        return CommonResponse.ok(userGroupService.endMembers(groupId, request));
    }

    // ------------------------------------------------------------- 권한연계
    @Operation(summary = "권한그룹 후보 조회 (연계 여부 포함)")
    @GetMapping("/{groupId}/auth-group-candidates")
    public CommonResponse<PageResponse<AuthGroupCandidateResponse>> getAuthCandidates(
            @PathVariable @Positive Long groupId,
            @Valid @ModelAttribute AuthGroupSearchRequest condition) {
        log.info("[Controller] UserGroupController.getAuthCandidates request");
        return CommonResponse.ok(userGroupService.searchAuthCandidates(groupId, condition));
    }

    /**
     * 메소드명 : getAuthLinks
     * 하는 일  : GET /api/user-groups/{groupId}/auth-groups 요청을 받아 userGroupService.searchAuthLinks 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<UserGroupAuthResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/user-groups/{groupId}/auth-groups 호출
     * </pre>
     */
    @Operation(summary = "현재 권한그룹(연계) 조회")
    @GetMapping("/{groupId}/auth-groups")
    public CommonResponse<PageResponse<UserGroupAuthResponse>> getAuthLinks(@PathVariable @Positive Long groupId,
            @Valid @ModelAttribute AuthGroupSearchRequest condition) {
        log.info("[Controller] UserGroupController.getAuthLinks request");
        return CommonResponse.ok(userGroupService.searchAuthLinks(groupId, condition));
    }

    /**
     * 메소드명 : linkAuthGroup
     * 하는 일  : POST /api/user-groups/{groupId}/auth-groups 요청을 받아 userGroupService.linkAuthGroup 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Long
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/user-groups/{groupId}/auth-groups 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 연계")
    @PostMapping("/{groupId}/auth-groups")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<Long> linkAuthGroup(@PathVariable @Positive Long groupId,
            @Valid @RequestBody AuthGroupLinkRequest request) {
        log.info("[Controller] UserGroupController.linkAuthGroup request");
        return CommonResponse.ok(userGroupService.linkAuthGroup(groupId, request));
    }

    /**
     * 메소드명 : endAuthLinks
     * 하는 일  : PATCH /api/user-groups/{groupId}/auth-groups/end 요청을 받아 userGroupService.endAuthLinks 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param groupId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Integer
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/user-groups/{groupId}/auth-groups/end 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 연계 종료")
    @PatchMapping("/{groupId}/auth-groups/end")
    public CommonResponse<Integer> endAuthLinks(@PathVariable @Positive Long groupId,
            @Valid @RequestBody UserGroupBulkEndRequest request) {
        log.info("[Controller] UserGroupController.endAuthLinks request");
        return CommonResponse.ok(userGroupService.endAuthLinks(groupId, request));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 사용자그룹 REST API 13개. 데이터 흐름: 요청 → Security(인증·CSRF) → @Valid → Service → CommonResponse(JSON).
 * - 개선 포인트 : 변경이력 조회는 이력 테이블 미생성(승인 범위)으로 제외. 추후 승인 시 추가.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 하위 리소스 URL : /{groupId}/members 처럼 소속을 경로로 표현하고, Service 가 groupId 로 범위를 고정한다.
 * 2) HTTP 메서드 의미 : 종료(soft delete)·상태변경은 부분 변경이라 PATCH, 전체 교체 수정은 PUT, 신규는 POST.
 * ============================================================================
 */
