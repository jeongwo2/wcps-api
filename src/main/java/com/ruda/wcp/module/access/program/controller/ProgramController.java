package com.ruda.wcp.module.access.program.controller;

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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.access.program.dto.request.ApiPermissionSaveRequest;
import com.ruda.wcp.module.access.program.dto.request.ProgramSaveRequest;
import com.ruda.wcp.module.access.program.dto.request.ProgramSearchRequest;
import com.ruda.wcp.module.access.program.dto.response.ApiPermissionResponse;
import com.ruda.wcp.module.access.program.dto.response.ProgramResponse;
import com.ruda.wcp.module.access.program.service.ProgramService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.controller.ProgramController
 * 프로그램 목적: 프로그램·API 관리, 권한그룹별 API 호출 허용 REST API (/api/access/programs, /api/access/roles/{id}/api-permissions)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "프로그램·API 관리")
@Slf4j
@RestController
@RequestMapping("/api/access")
@RequiredArgsConstructor
public class ProgramController {

    private final ProgramService programService;

    /**
     * 메소드명 : getPrograms
     * 하는 일  : GET /api/access/programs 요청을 받아 programService.getPrograms 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<ProgramResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/programs 호출
     * </pre>
     */
    @Operation(summary = "프로그램·API 목록 조회")
    @GetMapping("/programs")
    public CommonResponse<PageResponse<ProgramResponse>> getPrograms(@Valid @ModelAttribute ProgramSearchRequest condition) {
        log.info("[Controller] ProgramController.getPrograms request");
        return CommonResponse.ok(programService.getPrograms(condition));
    }

    /**
     * 메소드명 : createProgram
     * 하는 일  : POST /api/access/programs 요청을 받아 programService.createProgram 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - ProgramResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/access/programs 호출
     * </pre>
     */
    @Operation(summary = "프로그램·API 등록")
    @PostMapping("/programs")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<ProgramResponse> createProgram(@Valid @RequestBody ProgramSaveRequest request) {
        log.info("[Controller] ProgramController.createProgram request");
        return CommonResponse.ok(programService.createProgram(request));
    }

    /**
     * 메소드명 : updateProgram
     * 하는 일  : PUT /api/access/programs/{progId} 요청을 받아 programService.updateProgram 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param progId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - ProgramResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/access/programs/{progId} 호출
     * </pre>
     */
    @Operation(summary = "프로그램·API 수정")
    @PutMapping("/programs/{progId}")
    public CommonResponse<ProgramResponse> updateProgram(@PathVariable @Positive Long progId, @Valid @RequestBody ProgramSaveRequest request) {
        log.info("[Controller] ProgramController.updateProgram request");
        return CommonResponse.ok(programService.updateProgram(progId, request));
    }

    /**
     * 메소드명 : deleteProgram
     * 하는 일  : DELETE /api/access/programs/{progId} 요청을 받아 programService.deleteProgram 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param progId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/access/programs/{progId} 호출
     * </pre>
     */
    @Operation(summary = "프로그램·API 삭제")
    @DeleteMapping("/programs/{progId}")
    public CommonResponse<Void> deleteProgram(@PathVariable @Positive Long progId) {
        log.info("[Controller] ProgramController.deleteProgram request");
        programService.deleteProgram(progId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : getApiPermissions
     * 하는 일  : GET /api/access/roles/{authorGrpId}/api-permissions 요청을 받아 programService.getApiPermissions 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param authorGrpId 경로 변수
     * @return 공통 응답(CommonResponse) - List<ApiPermissionResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/access/roles/{authorGrpId}/api-permissions 호출
     * </pre>
     */
    @Operation(summary = "권한그룹의 API 호출 허용 조회 (사용 중인 모든 API, 기록 없으면 N)")
    @GetMapping("/roles/{authorGrpId}/api-permissions")
    public CommonResponse<List<ApiPermissionResponse>> getApiPermissions(@PathVariable @Positive Long authorGrpId) {
        log.info("[Controller] ProgramController.getApiPermissions request");
        return CommonResponse.ok(programService.getApiPermissions(authorGrpId));
    }

    /**
     * 메소드명 : saveApiPermissions
     * 하는 일  : PUT /api/access/roles/{authorGrpId}/api-permissions 요청을 받아 programService.saveApiPermissions 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param authorGrpId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/access/roles/{authorGrpId}/api-permissions 호출
     * </pre>
     */
    @Operation(summary = "권한그룹의 API 호출 허용 일괄 저장")
    @PutMapping("/roles/{authorGrpId}/api-permissions")
    public CommonResponse<Void> saveApiPermissions(@PathVariable @Positive Long authorGrpId,
            @Valid @RequestBody ApiPermissionSaveRequest request) {
        log.info("[Controller] ProgramController.saveApiPermissions request");
        programService.saveApiPermissions(authorGrpId, request);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 프로그램·API 관리 컨트롤러(/api/access). 데이터 흐름: 요청 → 검증 → ProgramService → CommonResponse.
 * - 사용처: 프로그램 목록·등록·수정·삭제, 권한그룹별 API 호출 허용 조회·저장 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
