package com.ruda.wcp.module.system.application.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.AvailabilityResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.SecureFileUtils;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.application.dto.request.SystemBaseRequest;
import com.ruda.wcp.module.system.application.dto.request.SystemSearchRequest;
import com.ruda.wcp.module.system.application.dto.request.SystemUpdateRequest;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.module.system.application.dto.response.SystemOperationSummaryResponse;
import com.ruda.wcp.module.system.application.dto.response.SystemResponse;
import com.ruda.wcp.module.system.application.service.ApplicationService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.application.controller.ApplicationController
 * 프로그램 목적: 시스템 관리 화면(CIM_SYS_MGT)의 REST API(/api/systems) 요청을 검증해 ApplicationService 로 전달한다.
 *  - 호환      : 기존 메뉴 관리가 쓰던 /api/system/applications 경로도 같은 메서드로 함께 받는다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 관리자 인가(AdministratorChecker)·업무 규칙은 Service 가 판단한다.
 *  - 사용처    : 시스템 목록·상세·등록·수정, 코드 중복 확인, 엑셀 다운로드, 운영 기준 현황
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Tag(name = "시스템 관리")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api")
@Validated // @RequestParam/@PathVariable 제약(@Positive 등) 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class ApplicationController {

    /** 엑셀(xlsx) 응답 Content-Type */
    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ApplicationService applicationService;

    /**
     * 메소드명 : getSystemOptions
     * 하는 일  : GET /api/system/applications 요청을 받아 applicationService.getSystems 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param useYn 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - List<SystemResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/system/applications 호출
     * </pre>
     */
    @Operation(summary = "시스템 선택 목록 조회 (기존 메뉴관리 API 호환)")
    @GetMapping("/system/applications")
    public CommonResponse<List<SystemResponse>> getSystemOptions(
            @RequestParam(required = false) @YesNo String useYn) {
        log.info("[Controller] ApplicationController.getSystemOptions request");
        return CommonResponse.ok(applicationService.getSystems(useYn));
    }

    /**
     * 메소드명 : getSystems
     * 하는 일  : GET /api/systems 요청을 받아 applicationService.searchSystems 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<SystemResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/systems 호출
     * </pre>
     */
    @Operation(summary = "시스템 목록 조회 (키워드·사용여부 + 페이징)")
    @GetMapping({ "/systems", "/com/systems" })
    public CommonResponse<PageResponse<SystemResponse>> getSystems(
            @Valid @ModelAttribute SystemSearchRequest request) {
        log.info("[Controller] ApplicationController.getSystems request");
        return CommonResponse.ok(applicationService.searchSystems(request));
    }

    /**
     * 메소드명 : checkSysCode
     * 하는 일  : GET /api 요청을 받아 applicationService.checkSysCode 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysCode 쿼리 파라미터
     * @param excludeSysId 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - AvailabilityResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api 호출
     * </pre>
     */
    @Operation(summary = "시스템 코드 사용 가능 여부 확인")
    @GetMapping({ "/systems/code-availability", "/system/applications/code-availability", "/com/systems/code-availability" })
    public CommonResponse<AvailabilityResponse> checkSysCode(
            @RequestParam @NotBlank @Size(max = 20) @UpperSnakeCode String sysCode,
            @RequestParam(required = false) @Positive Long excludeSysId) {
        log.info("[Controller] ApplicationController.checkSysCode request");
        return CommonResponse.ok(applicationService.checkSysCode(sysCode, excludeSysId));
    }

    /**
     * 메소드명 : exportSystems
     * 하는 일  : GET /api 요청을 받아 applicationService.exportSystems 를 호출해 결과를 파일 다운로드 응답으로 돌려준다.
     * @param request 검색 조건(쿼리 파라미터)
     * @return 파일 다운로드 응답
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api 호출
     * </pre>
     */
    @Operation(summary = "시스템 목록 엑셀 다운로드 (목록과 같은 검색 조건)")
    @GetMapping({ "/systems/export", "/system/applications/export", "/com/systems/export" })
    public ResponseEntity<byte[]> exportSystems(@Valid @ModelAttribute SystemSearchRequest request) {
        log.info("[Controller] ApplicationController.exportSystems request");
        ExportFile file = applicationService.exportSystems(request);
        return ResponseEntity.ok()
                .contentType(XLSX)
                // 공통 SecureFileUtils: 한글 파일명 인코딩 + 헤더 인젝션 방지
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    /**
     * 메소드명 : getSystem
     * 하는 일  : GET /api 요청을 받아 applicationService.getSystem 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @return 공통 응답(CommonResponse) - SystemResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api 호출
     * </pre>
     */
    @Operation(summary = "시스템 상세 조회")
    @GetMapping({ "/systems/{sysId}", "/system/applications/{sysId}", "/com/systems/{sysId}" })
    public CommonResponse<SystemResponse> getSystem(@PathVariable @Positive Long sysId) {
        log.info("[Controller] ApplicationController.getSystem request");
        return CommonResponse.ok(applicationService.getSystem(sysId));
    }

    /**
     * 메소드명 : getOperationSummary
     * 하는 일  : GET /api 요청을 받아 applicationService.getOperationSummary 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @return 공통 응답(CommonResponse) - SystemOperationSummaryResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api 호출
     * </pre>
     */
    @Operation(summary = "시스템 운영 기준 현황 (보안정책·시스템설정·권한그룹 사용 중 건수)")
    @GetMapping({ "/systems/{sysId}/operation-summary", "/system/applications/{sysId}/operation-summary", "/com/systems/{sysId}/operation-summary" })
    public CommonResponse<SystemOperationSummaryResponse> getOperationSummary(@PathVariable @Positive Long sysId) {
        log.info("[Controller] ApplicationController.getOperationSummary request");
        return CommonResponse.ok(applicationService.getOperationSummary(sysId));
    }

    /**
     * 메소드명 : createSystem
     * 하는 일  : POST /api 요청을 받아 applicationService.createSystem 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SystemResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api 호출
     * </pre>
     */
    @Operation(summary = "시스템 등록")
    @PostMapping({ "/systems", "/system/applications", "/com/systems" })
    @ResponseStatus(HttpStatus.CREATED) // 201 Created
    public CommonResponse<SystemResponse> createSystem(@Valid @RequestBody SystemBaseRequest request) {
        log.info("[Controller] ApplicationController.createSystem request");
        return CommonResponse.ok(applicationService.createSystem(request));
    }

    /**
     * 메소드명 : updateSystem
     * 하는 일  : PUT /api 요청을 받아 applicationService.updateSystem 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param sysId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - SystemResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api 호출
     * </pre>
     */
    @Operation(summary = "시스템 수정 (version 으로 동시 수정 확인)")
    @PutMapping({ "/systems/{sysId}", "/system/applications/{sysId}", "/com/systems/{sysId}" })
    public CommonResponse<SystemResponse> updateSystem(@PathVariable @Positive Long sysId,
            @Valid @RequestBody SystemUpdateRequest request) {
        log.info("[Controller] ApplicationController.updateSystem request");
        return CommonResponse.ok(applicationService.updateSystem(sysId, request));
    }
}

/* ============================================================================
 * [코드 리뷰] 시스템 REST 컨트롤러. 데이터 흐름: 요청 → 검증 → ApplicationService → CommonResponse(엑셀은 ResponseEntity).
 * - TODO:[개선안] 옛 경로(/system/applications)는 호환용이다. 화면 이전이 끝나면 제거해 경로를 하나로 줄인다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 경로 배열 매핑: @GetMapping({"/a","/b"}) 처럼 여러 주소를 한 메서드에 연결할 수 있다.
 * 2) @UpperSnakeCode: 시스템 코드를 대문자·숫자·밑줄 형식으로만 받는 공통 검증이다.
 * ============================================================================
 */
