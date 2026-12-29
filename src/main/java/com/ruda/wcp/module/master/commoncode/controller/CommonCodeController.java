package com.ruda.wcp.module.master.commoncode.controller;

import lombok.extern.slf4j.Slf4j;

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

import com.ruda.wcp.global.api.CommonResponse;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeBulkRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeSaveRequest;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeResponse;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupCreateRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupSearchRequest;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupUpdateRequest;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeGroupDetailResponse;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeGroupResponse;
import com.ruda.wcp.module.master.commoncode.service.CommonCodeService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.controller.CommonCodeController
 * 프로그램 목적: 화면의 공통코드 관리 요청(HTTP)을 받아 Service 에 넘기고, 결과를 공통 응답(JSON)으로 돌려준다.
 *  - 업무 설명: 3.1 공통코드 관리. 실제 URL = /wcps(context-path) + /api/master/code-groups
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 코드그룹 목록·상세 조회  2) 등록·수정  3) 삭제
 * 코딩 순서 : ① URL·HTTP 메서드 설계 → ② 요청 DTO + 검증 어노테이션 → ③ Service 호출 → ④ CommonResponse 로 감싸 반환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 * 원칙: 업무 로직·try-catch 를 두지 않는다. 입력 검증은 @Valid, 오류 응답은 GlobalExceptionHandler 가 담당한다.
 */
@Tag(name = "공통코드 관리") // Swagger(OpenAPI) 문서의 API 묶음 이름
@Slf4j
@RestController // REST API 컨트롤러 Bean 등록, 반환 객체를 JSON 으로 변환해 응답
@RequestMapping({ "/api/master/code-groups", "/api/com/code-groups" }) // 이 클래스 모든 API 의 공통 URL 앞부분
@RequiredArgsConstructor // final 필드 생성자 자동 생성 → Service 생성자 주입
public class CommonCodeController {

    private final CommonCodeService commonCodeService;

    /**
     * 메소드명 : getCodeGroups
     * 하는 일  : 코드그룹 목록 조회 (GET /api/master/code-groups?keyword=&amp;useYn=&amp;sort=&amp;page=&amp;size=)
     * @param condition 쿼리 파라미터를 담은 검색 DTO (검증 실패 시 400)
     * @return 200 + 목록·전체 건수
     */
    @Operation(summary = "코드그룹 목록 조회") // Swagger 문서 설명
    @GetMapping // 조회 요청(GET) 처리
    public CommonResponse<PageResponse<CodeGroupResponse>> getCodeGroups(
            @Valid @ModelAttribute CodeGroupSearchRequest condition) {
        log.info("[Controller] CommonCodeController.getCodeGroups request"); // @ModelAttribute: 쿼리 파라미터 → DTO, @Valid: 검증 실행
        return CommonResponse.ok(commonCodeService.getCodeGroups(condition));
    }

    /**
     * 메소드명 : getCodeGroup
     * 하는 일  : 코드그룹 상세 조회 (상세 코드 포함)
     * @param codeGrpId URL 경로의 코드그룹 PK (양수가 아니거나 숫자가 아니면 400)
     * @return 200 + 상세 / 없으면 404(CMC_001)
     */
    @Operation(summary = "코드그룹 상세 조회(상세 코드 포함)")
    @GetMapping("/{codeGrpId}")
    public CommonResponse<CodeGroupDetailResponse> getCodeGroup(
            @PathVariable @Positive Long codeGrpId) {
        log.info("[Controller] CommonCodeController.getCodeGroup request"); // @PathVariable: URL {codeGrpId} 값 바인딩, @Positive: 1 이상만 허용
        return CommonResponse.ok(commonCodeService.getCodeGroup(codeGrpId));
    }

    /**
     * 메소드명 : createCodeGroup
     * 하는 일  : 코드그룹 등록 (CSRF 토큰 필수)
     * @param request JSON 본문 → 등록 DTO (검증 실패 시 400)
     * @return 201 + 등록 결과 / 코드 중복 시 409(CMC_002)
     */
    @Operation(summary = "코드그룹 등록")
    @PostMapping // 등록 요청(POST) 처리
    @ResponseStatus(HttpStatus.CREATED) // 성공 시 HTTP 201 Created 응답
    public CommonResponse<CodeGroupResponse> createCodeGroup(
            @Valid @RequestBody CodeGroupCreateRequest request) {
        log.info("[Controller] CommonCodeController.createCodeGroup request"); // @RequestBody: JSON 본문 → DTO 변환
        return CommonResponse.ok(commonCodeService.createCodeGroup(request));
    }

    /**
     * 메소드명 : updateCodeGroup
     * 하는 일  : 코드그룹 수정 (PK 는 URL, 수정 값은 본문)
     * @param codeGrpId 코드그룹 PK
     * @param request   수정 DTO
     * @return 200 + 수정 결과 / 없으면 404(CMC_001)
     */
    @Operation(summary = "코드그룹 수정")
    @PutMapping("/{codeGrpId}") // 수정 요청(PUT) 처리
    public CommonResponse<CodeGroupResponse> updateCodeGroup(
            @PathVariable @Positive Long codeGrpId,
            @Valid @RequestBody CodeGroupUpdateRequest request) {
        log.info("[Controller] CommonCodeController.updateCodeGroup request");
        return CommonResponse.ok(commonCodeService.updateCodeGroup(codeGrpId, request));
    }

    /**
     * 메소드명 : deleteCodeGroup
     * 하는 일  : 코드그룹 삭제 (상세 코드가 없을 때만)
     * @param codeGrpId 코드그룹 PK
     * @return 200 (data 없음) / 없으면 404(CMC_001), 하위 코드가 있으면 409(CMC_003)
     */
    @Operation(summary = "코드그룹 삭제(상세 코드가 없을 때만)")
    @DeleteMapping("/{codeGrpId}") // 삭제 요청(DELETE) 처리
    public CommonResponse<Void> deleteCodeGroup(
            @PathVariable @Positive Long codeGrpId) {
        log.info("[Controller] CommonCodeController.deleteCodeGroup request");
        commonCodeService.deleteCodeGroup(codeGrpId);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : createCode
     * 하는 일  : 상세 코드 등록 (POST /{codeGrpId}/codes)
     * @return 201 + 등록 결과 / 그룹 없음 404(CMC_001), 코드값 중복 409(CMC_005)
     */
    @Operation(summary = "상세 코드 등록")
    @PostMapping("/{codeGrpId}/codes/batch")
    public CommonResponse<java.util.List<CodeResponse>> saveCodes(@PathVariable @Positive Long codeGrpId,
            @Valid @RequestBody com.ruda.wcp.module.master.commoncode.dto.request.CodeBatchSaveRequest request) {
        return CommonResponse.ok(commonCodeService.saveCodes(codeGrpId, request));
    }

    @PostMapping("/{codeGrpId}/codes")
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<CodeResponse> createCode(@PathVariable @Positive Long codeGrpId,
            @Valid @RequestBody CodeSaveRequest request) {
        log.info("[Controller] CommonCodeController.createCode request");
        return CommonResponse.ok(commonCodeService.createCode(codeGrpId, request));
    }

    /**
     * 메소드명 : updateCode
     * 하는 일  : 상세 코드 수정 (PUT /{codeGrpId}/codes/{cmmnCodeId})
     * @return 200 + 수정 결과 / 코드 없음 404(CMC_004), 코드값 중복 409(CMC_005)
     */
    @Operation(summary = "상세 코드 수정")
    @PutMapping("/{codeGrpId}/codes/{cmmnCodeId}")
    public CommonResponse<CodeResponse> updateCode(@PathVariable @Positive Long codeGrpId,
            @PathVariable @Positive Long cmmnCodeId, @Valid @RequestBody CodeSaveRequest request) {
        log.info("[Controller] CommonCodeController.updateCode request");
        return CommonResponse.ok(commonCodeService.updateCode(codeGrpId, cmmnCodeId, request));
    }

    /**
     * 메소드명 : deleteCodes
     * 하는 일  : 선택한 상세 코드 일괄 삭제 (DELETE /{codeGrpId}/codes, 본문에 PK 목록)
     * @return 200 / 코드 없음 404(CMC_004)
     */
    @Operation(summary = "상세 코드 일괄 삭제")
    @DeleteMapping("/{codeGrpId}/codes")
    public CommonResponse<Void> deleteCodes(@PathVariable @Positive Long codeGrpId,
            @Valid @RequestBody CodeBulkRequest request) {
        log.info("[Controller] CommonCodeController.deleteCodes request");
        commonCodeService.deleteCodes(codeGrpId, request);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : saveCodeOrder
     * 하는 일  : 상세 코드 정렬 순서 일괄 저장 (PUT /{codeGrpId}/codes/sort-order)
     * @return 200 / 정렬 순서 누락 400, 코드 없음 404(CMC_004)
     */
    @Operation(summary = "상세 코드 정렬 순서 저장")
    @PutMapping("/{codeGrpId}/codes/sort-order") // 고정 경로가 /codes/{cmmnCodeId} 보다 우선 매칭된다
    public CommonResponse<Void> saveCodeOrder(@PathVariable @Positive Long codeGrpId,
            @Valid @RequestBody CodeBulkRequest request) {
        log.info("[Controller] CommonCodeController.saveCodeOrder request");
        commonCodeService.saveCodeOrder(codeGrpId, request);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 공통코드 그룹 CRUD REST API 5개.
 * - 데이터 흐름 : HTTP 요청 → Security(인증·CSRF) → @Valid 검증 → Service → CommonResponse(JSON). 오류는 GlobalExceptionHandler 가 변환.
 * - 개선 포인트 : 메뉴 권한별 접근 제어(@PreAuthorize 등)는 인증·권한 모듈(module/auth) 완성 후 적용 필요.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) REST API : URL 은 "대상(명사)", HTTP 메서드는 "행위"를 나타낸다. GET=조회, POST=등록, PUT=수정, DELETE=삭제.
 * 2) @Valid : DTO 에 붙은 @NotBlank·@Size 같은 규칙을 Controller 진입 전에 검사한다. 실패하면 메서드가 실행되지 않고 400 응답이 나간다.
 * ============================================================================
 */
