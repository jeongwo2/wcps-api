package com.ruda.wcp.module.access.userrole.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityCopyRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityExportRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityHistorySearchRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthoritySaveRequest;
import com.ruda.wcp.module.access.userrole.dto.request.RoleUserAssignmentRequest;
import com.ruda.wcp.module.access.userrole.dto.response.SystemRoleGroupResponse;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthorityCopyResultResponse;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthorityDetailResponse;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthorityHistoryResponse;
import com.ruda.wcp.module.access.userrole.dto.response.UserAuthoritySaveResultResponse;
import com.ruda.wcp.module.access.userrole.dto.response.RoleUserAssignmentResultResponse;
import com.ruda.wcp.module.access.userrole.service.UserAuthorityService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.userrole.controller.UserAuthorityController
 * 프로그램 목적: 권한별 사원 화면(AMM_MAP_USR·AMM_MAP_GRP)의 REST API(/api/access/...) 요청을 검증해 UserAuthorityService 로 전달한다.
 *  - 재사용    : 사용자 검색은 사용자 관리(GET /api/system/users), 시스템 목록은 시스템 관리(GET /api/systems)를 쓴다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 관리자 인가(AdministratorChecker)·업무 규칙은 Service 가 판단한다.
 *  - 사용처    : 사용자별·권한그룹별 권한 부여, 권한 복사, 엑셀 다운로드, 권한 변경 이력 조회
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Tag(name = "권한별 사원")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/access")
@Validated // @PathVariable/@RequestParam 제약(@Positive 등) 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class UserAuthorityController {

    /** 엑셀(xlsx) 응답 Content-Type */
    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final UserAuthorityService userAuthorityService;

    /**
     * 메소드명 : getAuthorities
     * 하는 일  : GET /api/access/users/{userId}/authorities 요청을 받아 userAuthorityService.getAuthorities 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param userId 경로 변수
     * @param sysId 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - UserAuthorityDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/users/{userId}/authorities 호출
     * </pre>
     */
    @Operation(summary = "사용자 권한 상세 (사용자 정보 + 부여된 시스템 권한)")
    @GetMapping("/users/{userId}/authorities")
    public CommonResponse<UserAuthorityDetailResponse> getAuthorities(@PathVariable @Positive Long userId,
            @RequestParam(required = false) @Positive Long sysId) {
        log.info("[Controller] UserAuthorityController.getAuthorities request");
        return CommonResponse.ok(userAuthorityService.getAuthorities(userId, sysId));
    }

    /**
     * 메소드명 : getSystemRoleGroups
     * 하는 일  : GET /api/access/systems/{sysId}/role-groups 요청을 받아 userAuthorityService.getSystemRoleGroups 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @param userId 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<SystemRoleGroupResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/systems/{sysId}/role-groups 호출
     * </pre>
     */
    @Operation(summary = "시스템별 권한그룹 (대상 사용자 부여 여부 포함)")
    @GetMapping("/systems/{sysId}/role-groups")
    public CommonResponse<List<SystemRoleGroupResponse>> getSystemRoleGroups(@PathVariable @Positive Long sysId,
            @RequestParam @Positive Long userId) {
        log.info("[Controller] UserAuthorityController.getSystemRoleGroups request");
        return CommonResponse.ok(userAuthorityService.getSystemRoleGroups(sysId, userId));
    }

    /**
     * 메소드명 : saveAuthorities
     * 하는 일  : PUT /api/access/users/{userId}/authorities 요청을 받아 userAuthorityService.saveAuthorities 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param userId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - UserAuthoritySaveResultResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/access/users/{userId}/authorities 호출
     * </pre>
     */
    @Operation(summary = "사용자 권한 일괄 저장 (부여/기간변경/회수 + 변경 이력)")
    @PutMapping("/users/{userId}/authorities")
    public CommonResponse<UserAuthoritySaveResultResponse> saveAuthorities(@PathVariable @Positive Long userId,
            @Valid @RequestBody UserAuthoritySaveRequest request) {
        log.info("[Controller] UserAuthorityController.saveAuthorities request");
        return CommonResponse.ok(userAuthorityService.saveAuthorities(userId, request));
    }

    /**
     * 메소드명 : updateRoleUsers
     * 하는 일  : PUT /api/access/roles/{authorGrpId}/users 요청을 받아 userAuthorityService.updateRoleUsers 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param authorGrpId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - RoleUserAssignmentResultResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/access/roles/{authorGrpId}/users 호출
     * </pre>
     */
    @Operation(summary = "권한그룹 사용자 일괄 등록·회수")
    @PutMapping("/roles/{authorGrpId}/users")
    public CommonResponse<RoleUserAssignmentResultResponse> updateRoleUsers(
            @PathVariable @Positive Long authorGrpId,
            @Valid @RequestBody RoleUserAssignmentRequest request) {
        log.info("[Controller] UserAuthorityController.updateRoleUsers request");
        return CommonResponse.ok(userAuthorityService.updateRoleUsers(authorGrpId, request));
    }

    /**
     * 메소드명 : copyAuthorities
     * 하는 일  : POST /api/access/user-authority-copies 요청을 받아 userAuthorityService.copyAuthorities 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - UserAuthorityCopyResultResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/access/user-authority-copies 호출
     * </pre>
     */
    @Operation(summary = "부서원 권한 복사 (원본 사용자의 선택 권한 → 대상 사용자들)")
    @PostMapping("/user-authority-copies")
    public CommonResponse<UserAuthorityCopyResultResponse> copyAuthorities(
            @Valid @RequestBody UserAuthorityCopyRequest request) {
        log.info("[Controller] UserAuthorityController.copyAuthorities request");
        return CommonResponse.ok(userAuthorityService.copyAuthorities(request));
    }

    /**
     * 메소드명 : exportAuthorities
     * 하는 일  : POST /api/access/users/authorities/export 요청을 받아 userAuthorityService.exportAuthorities 를 호출해 결과를 파일 다운로드 응답으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 파일 다운로드 응답
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/access/users/authorities/export 호출
     * </pre>
     */
    @Operation(summary = "사용자 권한 엑셀 다운로드 (선택 사용자 또는 검색 조건)")
    @PostMapping("/users/authorities/export")
    public ResponseEntity<byte[]> exportAuthorities(@Valid @RequestBody UserAuthorityExportRequest request) {
        log.info("[Controller] UserAuthorityController.exportAuthorities request");
        ExportFile file = userAuthorityService.exportAuthorities(request);
        return ResponseEntity.ok()
                .contentType(XLSX)
                // 공통 SecureFileUtils: 한글 파일명 인코딩 + 헤더 인젝션 방지
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    /**
     * 메소드명 : getHistory
     * 하는 일  : GET /api/access/users/{userId}/authority-history 요청을 받아 userAuthorityService.getHistory 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param userId 경로 변수
     * @param cond 입력값
     * @return 공통 응답(CommonResponse) - PageResponse<UserAuthorityHistoryResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/users/{userId}/authority-history 호출
     * </pre>
     */
    @Operation(summary = "사용자 권한 변경 이력 조회 (기간 + 페이징)")
    @GetMapping("/users/{userId}/authority-history")
    public CommonResponse<PageResponse<UserAuthorityHistoryResponse>> getHistory(@PathVariable @Positive Long userId,
            @Valid UserAuthorityHistorySearchRequest cond) {
        log.info("[Controller] UserAuthorityController.getHistory request");
        return CommonResponse.ok(userAuthorityService.getHistory(userId, cond));
    }
}

/* ============================================================================
 * [코드 리뷰] 권한별 사원 REST 컨트롤러. 데이터 흐름: 요청 → 검증 → UserAuthorityService → CommonResponse(엑셀은 ResponseEntity).
 * - 엑셀 응답은 SecureFileUtils.attachmentHeader 로 파일명 인코딩과 헤더 인젝션을 막는다. 일괄 저장 결과에는 성공·건너뜀 건수가 담긴다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) @Validated: 클래스에 붙이면 @PathVariable·@RequestParam 의 제약(@Positive 등)도 검증한다.
 * 2) 일괄 저장: 한 번의 요청으로 부여·기간 변경·회수를 처리하고 변경 이력을 함께 남긴다.
 * ============================================================================
 */
