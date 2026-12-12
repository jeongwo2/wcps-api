package com.ruda.wcp.module.system.employee.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.response.SaveResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.util.WebRequestUtils;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeCreateRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeDeleteRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeExportRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeSearchRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeUpdateRequest;
import com.ruda.wcp.module.system.employee.dto.response.EmployeeCodeOptionResponse;
import com.ruda.wcp.module.system.employee.dto.response.EmployeeDetailResponse;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.module.system.employee.dto.response.EmployeeResponse;
import com.ruda.wcp.module.system.employee.service.EmployeeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.employee.controller.EmployeeController
 * 프로그램 목적: 사원관리 화면(UOM_EMP_MGT)의 REST API(/api/system/employees) 요청을 검증해 EmployeeService 로 전달한다.
 *  - 책임      : 요청 검증(@Valid·@Positive)·접속 IP 추출·응답 변환만 한다. 권한(관리자)·업무 규칙은 Service 가 판단한다.
 *  - 사용처    : 사원관리 화면 (목록·상세·등록·수정·삭제·엑셀 다운로드)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Tag(name = "사원 관리")
@Slf4j
@RestController
@RequestMapping("/api/system/employees")
@RequiredArgsConstructor
public class EmployeeController {

    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final EmployeeService employeeService;

    /**
     * 메소드명 : getEmployees
     * 하는 일  : GET /api/system/employees 요청을 받아 employeeService.getEmployees 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @param request 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - PageResponse<EmployeeResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/system/employees 호출
     * </pre>
     */
    @Operation(summary = "사원 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<EmployeeResponse>> getEmployees(
            @Valid @ModelAttribute EmployeeSearchRequest condition,
            HttpServletRequest request) {
        log.info("[Controller] EmployeeController.getEmployees request");
        return CommonResponse.ok(employeeService.getEmployees(condition, WebRequestUtils.getClientIp(request)));
    }

    /**
     * 메소드명 : exportEmployees
     * 하는 일  : POST /api/system/employees/export 요청을 받아 employeeService.exportEmployees 를 호출해 결과를 파일 다운로드 응답으로 돌려준다.
     * @param condition 요청 본문(Bean Validation 검증 대상)
     * @param request 요청 정보(접속 IP 추출용)
     * @return 파일 다운로드 응답
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/system/employees/export 호출
     * </pre>
     */
    @Operation(summary = "사원 엑셀 다운로드(개인정보 마스킹·다운로드 이력)")
    @PostMapping("/export")
    public ResponseEntity<byte[]> exportEmployees(
            @Valid @RequestBody EmployeeExportRequest condition,
            HttpServletRequest request) {
        log.info("[Controller] EmployeeController.exportEmployees request");
        ExportFile file = employeeService.exportEmployees(
                condition, WebRequestUtils.getClientIp(request));
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    /**
     * 메소드명 : getCodeOptions
     * 하는 일  : GET /api/system/employees/code-options 요청을 받아 employeeService.getCodeOptions 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - List<EmployeeCodeOptionResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/system/employees/code-options 호출
     * </pre>
     */
    @Operation(summary = "직급·직책 선택 목록(공통코드)")
    @GetMapping("/code-options")
    public CommonResponse<List<EmployeeCodeOptionResponse>> getCodeOptions() {
        log.info("[Controller] EmployeeController.getCodeOptions request");
        return CommonResponse.ok(employeeService.getCodeOptions());
    }

    /**
     * 메소드명 : getEmployee
     * 하는 일  : GET /api/system/employees/{employeeId} 요청을 받아 employeeService.getEmployee 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param employeeId 경로 변수
     * @param request 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - EmployeeDetailResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/system/employees/{employeeId} 호출
     * </pre>
     */
    @Operation(summary = "사원 상세 조회")
    @GetMapping("/{employeeId}")
    public CommonResponse<EmployeeDetailResponse> getEmployee(
            @PathVariable @Positive Long employeeId,
            HttpServletRequest request) {
        log.info("[Controller] EmployeeController.getEmployee request");
        return CommonResponse.ok(employeeService.getEmployee(employeeId, WebRequestUtils.getClientIp(request)));
    }

    /**
     * 메소드명 : createEmployee
     * 하는 일  : POST /api/system/employees 요청을 받아 employeeService.createEmployee 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param employee 요청 본문(Bean Validation 검증 대상)
     * @param request 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - SaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/system/employees 호출
     * </pre>
     */
    @Operation(summary = "사원 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<SaveResponse> createEmployee(
            @Valid @RequestBody EmployeeCreateRequest employee,
            HttpServletRequest request) {
        log.info("[Controller] EmployeeController.createEmployee request");
        return CommonResponse.ok(employeeService.createEmployee(employee, WebRequestUtils.getClientIp(request)));
    }

    /**
     * 메소드명 : updateEmployee
     * 하는 일  : PUT /api/system/employees/{employeeId} 요청을 받아 employeeService.updateEmployee 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param employeeId 경로 변수
     * @param employee 요청 본문(Bean Validation 검증 대상)
     * @param request 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - SaveResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/system/employees/{employeeId} 호출
     * </pre>
     */
    @Operation(summary = "사원 수정")
    @PutMapping("/{employeeId}")
    public CommonResponse<SaveResponse> updateEmployee(
            @PathVariable @Positive Long employeeId,
            @Valid @RequestBody EmployeeUpdateRequest employee,
            HttpServletRequest request) {
        log.info("[Controller] EmployeeController.updateEmployee request");
        return CommonResponse.ok(employeeService.updateEmployee(employeeId, employee, WebRequestUtils.getClientIp(request)));
    }

    /**
     * 메소드명 : deleteEmployee
     * 하는 일  : DELETE /api/system/employees/{employeeId} 요청을 받아 employeeService.deleteEmployee 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param employeeId 경로 변수
     * @param requestBody 요청 본문(Bean Validation 검증 대상)
     * @param request 요청 정보(접속 IP 추출용)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/system/employees/{employeeId} 호출
     * </pre>
     */
    @Operation(summary = "사원 삭제(사용 중지)")
    @DeleteMapping("/{employeeId}")
    public CommonResponse<Void> deleteEmployee(
            @PathVariable @Positive Long employeeId,
            @Valid @RequestBody EmployeeDeleteRequest requestBody,
            HttpServletRequest request) {
        log.info("[Controller] EmployeeController.deleteEmployee request");
        employeeService.deleteEmployee(employeeId, requestBody, WebRequestUtils.getClientIp(request));
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 사원 REST 컨트롤러. 데이터 흐름: 요청 → 검증 → 접속 IP(WebRequestUtils) → Service → CommonResponse / 엑셀 응답.
 * - 엑셀 다운로드는 GET 이 아닌 POST(/export)다. 다운로드 사유를 본문으로 받아 개인정보 접근 이력에 남기기 위해서다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 검증과 변환만 하고 업무 판단은 Service 에 둔다. 테스트와 재사용이 쉬워진다.
 * 2) Content-Disposition: 응답을 "파일 다운로드"로 처리하라고 브라우저에 알리는 헤더. 파일명은 SecureFileUtils 로 안전하게 만든다.
 * ============================================================================
 */
