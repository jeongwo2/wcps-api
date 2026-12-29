package com.ruda.wcp.module.system.user.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.system.user.dto.request.UserCreateRequest;
import com.ruda.wcp.module.system.user.dto.request.UserExportRequest;
import com.ruda.wcp.module.system.user.dto.request.UserSearchRequest;
import com.ruda.wcp.module.system.user.dto.request.UserUnlockRequest;
import com.ruda.wcp.module.system.user.dto.request.UserUpdateRequest;
import com.ruda.wcp.module.system.user.dto.response.UserCreateResponse;
import com.ruda.wcp.module.system.user.dto.response.UserDetailResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.module.system.user.dto.response.UserResponse;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse;
import com.ruda.wcp.module.system.user.dto.response.UserUpdateResponse;
import com.ruda.wcp.module.system.user.service.UserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.user.controller.UserController
 * 프로그램 목적: 사용자 관리 화면의 요청을 받아 Service 에 넘기고, 공통 응답(JSON) 또는 엑셀 파일로 돌려준다.
 *  - 업무 설명: 1.1 사용자 관리. 실제 URL = /wcps + /api/system/users
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·상세·ID 중복 확인  2) 등록·수정  3) 잠금 해제  4) 엑셀 다운로드
 * 코딩 순서 : ① URL 설계 → ② 요청 DTO·검증 → ③ Service 호출 → ④ CommonResponse / 파일 응답
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 * 원칙: 업무 로직·try-catch 없음. HTTP 객체는 여기서만 다루고 Service 에는 IP 문자열만 넘긴다.
 */
@Tag(name = "사용자 관리")
@Slf4j
@RestController
// 사용자 API는 기존 /api/system/users 경로를 유지하고 부서 소속 목록은 /api/departments 아래에 함께 제공한다.
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    /** 사용자 관리 기본 경로 (/api/system/users) */
    // 관리자 화면 경로도 같은 서비스와 권한 검사를 사용한다.
    private static final String USERS = "/system/users";
    private static final String ADMIN_USERS = "/admin/users";

    private final UserService userService;
    @GetMapping({ USERS + "/summary", ADMIN_USERS + "/summary" })
    public CommonResponse<com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Summary> summary(
            @Valid @ModelAttribute UserSearchRequest condition) {
        log.info("[Controller] UserController.summary request"); return CommonResponse.ok(userService.summary(condition)); }
    @GetMapping({ USERS + "/management-number-availability", ADMIN_USERS + "/management-number-availability" })
    public CommonResponse<AvailabilityResponse> managementNumber(@RequestParam @Pattern(regexp="[A-Za-z0-9_-]{1,30}") String number,
            @RequestParam(required=false) @Positive Long exclude) {
        log.info("[Controller] UserController.managementNumber request"); return CommonResponse.ok(userService.managementNumber(number,exclude)); }
    @GetMapping({ USERS + "/staff-number-availability", ADMIN_USERS + "/staff-number-availability" })
    public CommonResponse<AvailabilityResponse> staffNumber(@RequestParam @Size(min=1,max=30) String number,
            @RequestParam(required=false) @Positive Long exclude) {
        log.info("[Controller] UserController.staffNumber request"); return CommonResponse.ok(userService.staffNumber(number,exclude)); }
    @GetMapping({ USERS + "/{userId}/activity", ADMIN_USERS + "/{userId}/activity" })
    public CommonResponse<com.ruda.wcp.module.system.user.dto.response.UserWorkspace.Activity> activity(@PathVariable @Positive long userId) {
        log.info("[Controller] UserController.activity request"); return CommonResponse.ok(userService.activity(userId)); }
    @PostMapping({ USERS + "/{userId}/reset-password", ADMIN_USERS + "/{userId}/reset-password", ADMIN_USERS + "/{userId}/password-reset" })
    public ResponseEntity<CommonResponse<UserCreateResponse>> reset(@PathVariable @Positive long userId,
            @Valid @RequestBody com.ruda.wcp.module.system.user.dto.request.UserSecurityAction action, HttpServletRequest request) {
        log.info("[Controller] UserController.reset request");
        return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(CommonResponse.ok(userService.resetPassword(userId,action,WebRequestUtils.getClientIp(request))));
    }
    @PostMapping({ USERS + "/{userId}/disable", ADMIN_USERS + "/{userId}/disable" })
    public CommonResponse<Void> disable(@PathVariable @Positive long userId,
            @Valid @RequestBody com.ruda.wcp.module.system.user.dto.request.UserSecurityAction action, HttpServletRequest request) {
        log.info("[Controller] UserController.disable request");
        userService.disable(userId,action,WebRequestUtils.getClientIp(request)); return CommonResponse.ok();
    }

    /**
     * 메소드명 : getUsers
     * 하는 일  : GET /api 요청을 받아 userService.getUsers 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<UserResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api 호출
     * </pre>
     */
    @Operation(summary = "사용자 목록 조회")
    @GetMapping({ USERS, ADMIN_USERS + "/accounts", "/admin/users/histories/targets", "/admin/appointments/targets" })
    public CommonResponse<PageResponse<UserResponse>> getUsers(@Valid @ModelAttribute UserSearchRequest condition) {
        log.info("[Controller] UserController.getUsers request");
        return CommonResponse.ok(userService.getUsers(condition));
    }

    // [변경 2026.11.12] 조직·부서 명세의 소속 사용자 조회. 사용자 목록 기능을 재사용하고, 부서 모듈이 사용자 모듈을
    //                   참조하지 않도록(순환 참조 방지) 사용자 Controller 에 둔다
    @Operation(summary = "부서 소속 사용자 조회 (page, size, sort)")
    @GetMapping({ "/departments/{deptId}/users", "/system/departments/{deptId}/users" })
    public CommonResponse<PageResponse<UserResponse>> getDepartmentUsers(@PathVariable @Positive Long deptId,
            @Valid @ModelAttribute UserSearchRequest condition) {
        log.info("[Controller] UserController.getDepartmentUsers request");
        return CommonResponse.ok(userService.getDepartmentUsers(deptId, condition));
    }

    /**
     * 메소드명 : checkLoginId
     * 하는 일  : GET /api 요청을 받아 userService.isLoginIdAvailable 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param loginId 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - AvailabilityResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api 호출
     * </pre>
     */
    @Operation(summary = "로그인 ID 사용 가능 여부 확인")
    @GetMapping({ USERS + "/login-id-availability", ADMIN_USERS + "/login-id-availability" }) // 고정 경로가 /{userId} 보다 우선 매칭된다
    public CommonResponse<AvailabilityResponse> checkLoginId(
            @RequestParam @NotBlank @Size(max = 50) @Pattern(regexp = UserCreateRequest.LOGIN_ID_REGEXP) String loginId) {
        log.info("[Controller] UserController.checkLoginId request");
        return CommonResponse.ok(userService.isLoginIdAvailable(loginId));
    }

    /**
     * 메소드명 : getUser
     * 하는 일  : GET /api 요청을 받아 userService.getUser 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param userId 경로 변수
     * @return 공통 응답(CommonResponse) - UserDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api 호출
     * </pre>
     */
    @Operation(summary = "사용자 상세 조회(기본정보·부서·권한·잠금 상태)")
    @GetMapping({ USERS + "/{userId}", ADMIN_USERS + "/{userId}" })
    public CommonResponse<UserDetailResponse> getUser(@PathVariable @Positive Long userId) {
        log.info("[Controller] UserController.getUser request");
        return CommonResponse.ok(userService.getUser(userId));
    }

    /**
     * 메소드명 : createUser
     * 하는 일  : POST /api 요청을 받아 userService.createUser 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - UserCreateResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api 호출
     * </pre>
     */
    @Operation(summary = "사용자 등록(임시 비밀번호 발급)")
    @PostMapping({ USERS, ADMIN_USERS })
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<CommonResponse<UserCreateResponse>> createUser(@Valid @RequestBody UserCreateRequest request) {
        log.info("[Controller] UserController.createUser request");
        return ResponseEntity.status(HttpStatus.CREATED).cacheControl(org.springframework.http.CacheControl.noStore()).body(CommonResponse.ok(userService.createUser(request)));
    }

    /**
     * 메소드명 : updateUser
     * 하는 일  : PUT /api 요청을 받아 userService.updateUser 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param userId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - UserUpdateResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api 호출
     * </pre>
     */
    @Operation(summary = "사용자 수정(버전값 필수)")
    @PutMapping({ USERS + "/{userId}", ADMIN_USERS + "/{userId}" })
    public CommonResponse<UserUpdateResponse> updateUser(
            @PathVariable @Positive Long userId,
            @Valid @RequestBody UserUpdateRequest request) {
        log.info("[Controller] UserController.updateUser request");
        return CommonResponse.ok(userService.updateUser(userId, request));
    }

    /**
     * 메소드명 : unlockUsers
     * 하는 일  : POST /api 요청을 받아 userService.unlockUsers 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @param httpRequest 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - UserUnlockResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api 호출
     * </pre>
     */
    @Operation(summary = "계정 잠금 일괄 해제")
    @PostMapping({ USERS + "/unlock", ADMIN_USERS + "/unlock" })
    public CommonResponse<UserUnlockResponse> unlockUsers(
            @Valid @RequestBody UserUnlockRequest request, HttpServletRequest httpRequest) {
        log.info("[Controller] UserController.unlockUsers request");
        return CommonResponse.ok(userService.unlockUsers(request, WebRequestUtils.getClientIp(httpRequest)));
    }

    /**
     * 메소드명 : exportUsers
     * 하는 일  : POST /api 요청을 받아 userService.exportUsers 를 호출해 결과를 파일 다운로드 응답으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @param httpRequest 요청 정보(접속 IP 추출용)
     * @return 파일 다운로드 응답
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api 호출
     * </pre>
     */
    @Operation(summary = "사용자 엑셀 다운로드(마스킹·다운로드 이력)")
    @PostMapping({ USERS + "/export", ADMIN_USERS + "/export" })
    public ResponseEntity<byte[]> exportUsers(
            @Valid @RequestBody UserExportRequest request, HttpServletRequest httpRequest) {
        log.info("[Controller] UserController.exportUsers request");
        ExportFile file = userService.exportUsers(request, WebRequestUtils.getClientIp(httpRequest));
        return ResponseEntity.ok()
                .contentType(XLSX)
                // 공통 SecureFileUtils: 한글 파일명 인코딩 + 헤더 인젝션 방지
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 사용자 관리 REST API 7개 (부서·권한그룹 선택 목록은 각 모듈: /api/system/departments/options, /api/access/roles/options).
 * - 데이터 흐름 : HTTP → Security(인증·CSRF) → @Valid → Service(관리자 확인) → CommonResponse / xlsx.
 * - 개선 포인트 : 메뉴 권한 체계 완성 후 엑셀 다운로드는 메뉴의 excel_yn 권한으로도 확인.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 경로 우선순위 : /login-id-availability 같은 고정 경로는 /{userId} 패턴보다 먼저 매칭된다.
 * 2) 파일 응답 : JSON 대신 바이트와 Content-Type·Content-Disposition 헤더를 보내면 브라우저가 파일로 저장한다.
 * ============================================================================
 */
