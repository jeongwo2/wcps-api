package com.ruda.wcp.module.system.organization.controller;

import lombok.extern.slf4j.Slf4j;

import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentMemberSearch;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentOrderRequest;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentMemberResponse;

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
import com.ruda.wcp.global.response.AvailabilityResponse;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentBaseRequest;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentStatusRequest;
import com.ruda.wcp.module.system.organization.dto.request.DepartmentUpdateRequest;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentDetailResponse;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentOptionResponse;
import com.ruda.wcp.module.system.organization.dto.response.DepartmentTreeResponse;
import com.ruda.wcp.module.system.organization.service.DepartmentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.organization.controller.DepartmentController
 * 프로그램 목적: 조직·부서 관리 화면(UOM_DEPT_MGT)의 REST API(/api/system/departments) 요청을 검증해 DepartmentService 로 전달한다.
 *  - 주의      : 소속 사용자 조회(GET /api/system/departments/{deptId}/users)는 사용자 모듈 UserController 에 있다.
 *                사용자 모듈이 부서 모듈을 참조하므로 반대로 참조하면 순환 참조가 되기 때문이다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 관리자 인가·업무 규칙은 Service 가 판단한다.
 *  - 사용처    : 조직 트리 화면 (트리·검색·상세·등록·수정·사용 상태 변경·삭제), 부서 선택 목록
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Tag(name = "조직·부서 관리")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping({ "/api/departments", "/api/system/departments" })
@RequiredArgsConstructor // final 필드 생성자 주입
public class DepartmentController {

    private final DepartmentService departmentService;

    @GetMapping("/{deptId}/members")
    public CommonResponse<PageResponse<DepartmentMemberResponse>> members(
            @PathVariable @Positive long deptId, @Valid @org.springframework.web.bind.annotation.ModelAttribute DepartmentMemberSearch search) {
        log.info("[Controller] DepartmentController.members request");
        return CommonResponse.ok(departmentService.members(deptId, search));
    }

    @PutMapping("/order")
    public CommonResponse<Void> saveOrder(@Valid @RequestBody DepartmentOrderRequest request) {
        log.info("[Controller] DepartmentController.saveOrder request");
        departmentService.saveOrder(request); return CommonResponse.ok();
    }

    @GetMapping("/export")
    public org.springframework.http.ResponseEntity<byte[]> export() {
        log.info("[Controller] DepartmentController.export request");
        var file = departmentService.export();
        return org.springframework.http.ResponseEntity.ok().header("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                .header("Content-Disposition", SecureFileUtils.attachmentHeader(file.fileName()))
                .header("Cache-Control", "no-store").header("X-Content-Type-Options", "nosniff").body(file.content());
    }

    /**
     * 메소드명 : getDepartmentOptions
     * 하는 일  : GET /options 요청을 받아 departmentService.getDepartmentOptions 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - List<DepartmentOptionResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /options 호출
     * </pre>
     */
    @Operation(summary = "부서 선택 목록 조회(사용 중인 부서)")
    @GetMapping("/options")
    public CommonResponse<List<DepartmentOptionResponse>> getDepartmentOptions() {
        log.info("[Controller] DepartmentController.getDepartmentOptions request");
        return CommonResponse.ok(departmentService.getDepartmentOptions());
    }

    /**
     * 메소드명 : getDepartmentTree
     * 하는 일  : GET /tree 요청을 받아 departmentService.getDepartmentTree 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param includeInactive 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<DepartmentTreeResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /tree 호출
     * </pre>
     */
    @Operation(summary = "부서 전체 트리 조회")
    @GetMapping("/tree")
    public CommonResponse<List<DepartmentTreeResponse>> getDepartmentTree(
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        log.info("[Controller] DepartmentController.getDepartmentTree request");
        return CommonResponse.ok(departmentService.getDepartmentTree(null, includeInactive));
    }

    /**
     * 메소드명 : searchDepartmentTree
     * 하는 일  : GET /tree/search 요청을 받아 departmentService.getDepartmentTree 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param keyword 쿼리 파라미터
     * @param includeInactive 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<DepartmentTreeResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /tree/search 호출
     * </pre>
     */
    @Operation(summary = "부서 트리 검색 (부서명·코드, 상위 경로 포함)")
    @GetMapping("/tree/search")
    public CommonResponse<List<DepartmentTreeResponse>> searchDepartmentTree(
            @RequestParam @NotBlank @Size(max = 100) String keyword,
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        log.info("[Controller] DepartmentController.searchDepartmentTree request");
        return CommonResponse.ok(departmentService.getDepartmentTree(keyword, includeInactive));
    }

    /**
     * 메소드명 : checkDepartmentCode
     * 하는 일  : GET /code/check 요청을 받아 departmentService.checkDeptCode 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param departmentCode 쿼리 파라미터
     * @param excludeDepartmentId 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - AvailabilityResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /code/check 호출
     * </pre>
     */
    @Operation(summary = "부서 코드 사용 가능 여부 확인")
    @GetMapping("/code/check")
    public CommonResponse<AvailabilityResponse> checkDepartmentCode(
            @RequestParam @NotBlank @Pattern(regexp = DepartmentBaseRequest.DEPT_CODE_REGEX) String departmentCode,
            @RequestParam(required = false) @Positive Long excludeDepartmentId) {
        log.info("[Controller] DepartmentController.checkDepartmentCode request");
        return CommonResponse.ok(departmentService.checkDeptCode(departmentCode, excludeDepartmentId));
    }

    /**
     * 메소드명 : checkDeptCode
     * 하는 일  : GET /code-availability 요청을 받아 departmentService.checkDeptCode 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param deptCode 쿼리 파라미터
     * @param excludeDeptId 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - AvailabilityResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /code-availability 호출
     * </pre>
     */
    @Operation(summary = "부서 코드 사용 가능 여부 확인")
    @GetMapping("/code-availability") // 고정 경로가 /{deptId} 보다 우선 매칭된다
    public CommonResponse<AvailabilityResponse> checkDeptCode(
            @RequestParam @NotBlank @Pattern(regexp = DepartmentBaseRequest.DEPT_CODE_REGEX) String deptCode,
            @RequestParam(required = false) @Positive Long excludeDeptId) {
        log.info("[Controller] DepartmentController.checkDeptCode request");
        return CommonResponse.ok(departmentService.checkDeptCode(deptCode, excludeDeptId));
    }

    /**
     * 메소드명 : getDepartment
     * 하는 일  : GET /{deptId} 요청을 받아 departmentService.getDepartment 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param deptId 경로 변수
     * @return 공통 응답(CommonResponse) - DepartmentDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /{deptId} 호출
     * </pre>
     */
    @Operation(summary = "부서 상세 조회")
    @GetMapping("/{deptId}")
    public CommonResponse<DepartmentDetailResponse> getDepartment(@PathVariable @Positive Long deptId) {
        log.info("[Controller] DepartmentController.getDepartment request");
        return CommonResponse.ok(departmentService.getDepartment(deptId));
    }

    /**
     * 메소드명 : createDepartment
     * 하는 일  : POST  요청을 받아 departmentService.createDepartment 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DepartmentDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST  호출
     * </pre>
     */
    @Operation(summary = "부서 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED) // 201 Created
    public CommonResponse<DepartmentDetailResponse> createDepartment(@Valid @RequestBody DepartmentBaseRequest request) {
        log.info("[Controller] DepartmentController.createDepartment request");
        return CommonResponse.ok(departmentService.createDepartment(request));
    }

    /**
     * 메소드명 : updateDepartment
     * 하는 일  : PUT /{deptId} 요청을 받아 departmentService.updateDepartment 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param deptId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DepartmentDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /{deptId} 호출
     * </pre>
     */
    @Operation(summary = "부서 수정 (version 으로 동시 수정 확인)")
    @PutMapping("/{deptId}")
    public CommonResponse<DepartmentDetailResponse> updateDepartment(@PathVariable @Positive Long deptId,
            @Valid @RequestBody DepartmentUpdateRequest request) {
        log.info("[Controller] DepartmentController.updateDepartment request");
        return CommonResponse.ok(departmentService.updateDepartment(deptId, request));
    }

    /**
     * 메소드명 : changeStatus
     * 하는 일  : PATCH /{deptId}/status 요청을 받아 departmentService.changeStatus 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param deptId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DepartmentDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /{deptId}/status 호출
     * </pre>
     */
    @Operation(summary = "부서 사용 상태 변경 (미사용 = 소프트 삭제)")
    @PatchMapping("/{deptId}/status")
    public CommonResponse<DepartmentDetailResponse> changeStatus(@PathVariable @Positive Long deptId,
            @Valid @RequestBody DepartmentStatusRequest request) {
        log.info("[Controller] DepartmentController.changeStatus request");
        return CommonResponse.ok(departmentService.changeStatus(deptId, request.getUseYn()));
    }

    /**
     * 메소드명 : deleteDepartment
     * 하는 일  : DELETE /{deptId} 요청을 받아 departmentService.deleteDepartment 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param deptId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /{deptId} 호출
     * </pre>
     */
    @Operation(summary = "부서 삭제 (하위 부서·소속 사용자가 없을 때만)")
    @DeleteMapping("/{deptId}")
    public CommonResponse<Void> deleteDepartment(@PathVariable @Positive Long deptId) {
        log.info("[Controller] DepartmentController.deleteDepartment request");
        departmentService.deleteDepartment(deptId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 부서 REST 컨트롤러. 데이터 흐름: 요청 → 검증 → DepartmentService → CommonResponse.
 * - TODO:[개선안] 코드 중복 확인 경로가 2개다(/code/check, /code-availability). 화면이 새 경로로 통일되면 옛 경로를 제거한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 트리 조회: 부모 ID 로 연결된 목록을 부모-자식 구조로 바꿔 내려 준다. 검색 시 상위 경로도 함께 포함해 위치를 알 수 있게 한다.
 * 2) 소프트 삭제: 행을 지우지 않고 use_yn 만 바꿔 이력과 참조 데이터를 보존한다(상태 변경 API).
 * ============================================================================
 */
