package com.ruda.wcp.module.content.filepolicy.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.content.filepolicy.dto.request.FilePolicySaveRequest;
import com.ruda.wcp.module.content.filepolicy.dto.request.FilePolicySearchRequest;
import com.ruda.wcp.module.content.filepolicy.dto.response.FilePolicyResponse;
import com.ruda.wcp.module.content.filepolicy.service.FilePolicyService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.filepolicy.controller.FilePolicyController
 * 프로그램 목적: 파일 업로드 정책 REST API (/api/content/file-policies)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "파일 업로드 정책")
@Slf4j
@RestController
@RequestMapping({"/api/content/file-policies", "/api/com/files/policies"})
@RequiredArgsConstructor
public class FilePolicyController {

    private final FilePolicyService filePolicyService;

    /**
     * 메소드명 : getPolicies
     * 하는 일  : GET /api/content/file-policies 요청을 받아 filePolicyService.getPolicies 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<FilePolicyResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/content/file-policies 호출
     * </pre>
     */
    @Operation(summary = "파일 정책 목록 조회")
    @GetMapping
    public CommonResponse<PageResponse<FilePolicyResponse>> getPolicies(@Valid @ModelAttribute FilePolicySearchRequest condition) {
        log.info("[Controller] FilePolicyController.getPolicies request");
        return CommonResponse.ok(filePolicyService.getPolicies(condition));
    }

    /**
     * 메소드명 : createPolicy
     * 하는 일  : POST /api/content/file-policies 요청을 받아 filePolicyService.createPolicy 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - FilePolicyResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/content/file-policies 호출
     * </pre>
     */
    @Operation(summary = "파일 정책 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<FilePolicyResponse> createPolicy(@Valid @RequestBody FilePolicySaveRequest request) {
        log.info("[Controller] FilePolicyController.createPolicy request");
        return CommonResponse.ok(filePolicyService.createPolicy(request));
    }

    /**
     * 메소드명 : updatePolicy
     * 하는 일  : PUT /api/content/file-policies/{filePolicyId} 요청을 받아 filePolicyService.updatePolicy 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param filePolicyId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - FilePolicyResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/content/file-policies/{filePolicyId} 호출
     * </pre>
     */
    @Operation(summary = "파일 정책 수정")
    @PutMapping("/{filePolicyId}")
    public CommonResponse<FilePolicyResponse> updatePolicy(@PathVariable @Positive Long filePolicyId,
            @Valid @RequestBody FilePolicySaveRequest request) {
        log.info("[Controller] FilePolicyController.updatePolicy request");
        return CommonResponse.ok(filePolicyService.updatePolicy(filePolicyId, request));
    }

    /**
     * 메소드명 : deletePolicy
     * 하는 일  : DELETE /api/content/file-policies/{filePolicyId} 요청을 받아 filePolicyService.deletePolicy 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param filePolicyId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/content/file-policies/{filePolicyId} 호출
     * </pre>
     */
    @Operation(summary = "파일 정책 삭제")
    @DeleteMapping("/{filePolicyId}")
    public CommonResponse<Void> deletePolicy(@PathVariable @Positive Long filePolicyId) {
        log.info("[Controller] FilePolicyController.deletePolicy request");
        filePolicyService.deletePolicy(filePolicyId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 파일 정책 컨트롤러(/api/content/file-policies). 목록·등록·수정·삭제.
 * - 사용처: 업로드 정책 관리 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
