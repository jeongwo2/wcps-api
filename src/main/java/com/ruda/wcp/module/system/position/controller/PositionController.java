package com.ruda.wcp.module.system.position.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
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
import com.ruda.wcp.module.system.position.dto.request.PositionCreateRequest;
import com.ruda.wcp.module.system.position.dto.request.PositionDeleteRequest;
import com.ruda.wcp.module.system.position.dto.request.PositionSearchRequest;
import com.ruda.wcp.module.system.position.dto.request.PositionSortOrderRequest;
import com.ruda.wcp.module.system.position.dto.request.PositionStandardType;
import com.ruda.wcp.module.system.position.dto.request.PositionUpdateRequest;
import com.ruda.wcp.module.system.position.dto.request.PositionUseStatusRequest;
import com.ruda.wcp.module.system.position.dto.request.PositionHistorySearchRequest;
import com.ruda.wcp.module.system.position.dto.response.PositionHistoryResponse;
import com.ruda.wcp.module.system.position.dto.response.PositionSystemResponse;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.module.system.position.dto.response.PositionResponse;
import com.ruda.wcp.module.system.position.service.PositionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruda.wcp.module.system.position.PositionPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.controller.PositionController
 * 프로그램 목적: 직급·직책 기준 관리(UOM_POS_MGT) 화면 요청을 받아 Service 에 넘기고, 결과를 공통 응답(JSON)으로 돌려준다.
 *  - 업무 설명: 실제 URL = /wcps(context-path) + /api/hr/position
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록·상세·코드중복·엑셀  2) 등록·수정·삭제  3) 사용여부·정렬순서 일괄 변경
 * 코딩 순서 : ① URL·HTTP 메서드 설계 → ② 요청 DTO + 검증 → ③ Service 호출 → ④ CommonResponse 로 감싸 반환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 * 원칙: 업무 로직·try-catch 를 두지 않는다. 입력 검증은 @Valid, 오류 응답은 GlobalExceptionHandler, 인가는 Service 의 AdministratorChecker.
 */
@Tag(name = "직급·직책 기준 관리")
@Slf4j
@RestController
// 두 경로 모두 같은 검증과 저장 로직을 사용한다.
@RequestMapping({ "/api/hr/position", "/api/admin/positions" })
@Validated // @RequestParam/@PathVariable 제약 검증 활성화
@RequiredArgsConstructor
public class PositionController {

    /** 엑셀(xlsx) 응답 Content-Type */
    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final PositionService positionService;

    /**
     * 메소드명 : getSystems
     * 하는 일  : GET /api/hr/position/systems 요청을 받아 positionService.getSystems 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - java.util.List<PositionSystemResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/hr/position/systems 호출
     * </pre>
     */
    @GetMapping("/systems")
    public CommonResponse<java.util.List<PositionSystemResponse>> getSystems() {
        log.info("[Controller] PositionController.getSystems request");
        return CommonResponse.ok(positionService.getSystems());
    }

    /**
     * 메소드명 : getHistories
     * 하는 일  : GET /api/hr/position/{positionId}/histories 요청을 받아 positionService.getHistories 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param positionId 경로 변수
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<PositionHistoryResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/hr/position/{positionId}/histories 호출
     * </pre>
     */
    @GetMapping("/{positionId}/histories")
    public CommonResponse<PageResponse<PositionHistoryResponse>> getHistories(
            @PathVariable @Positive Long positionId,
            @Valid @ModelAttribute PositionHistorySearchRequest condition) {
        log.info("[Controller] PositionController.getHistories request");
        return CommonResponse.ok(positionService.getHistories(positionId, condition));
    }

    /**
     * 메소드명 : getPositions
     * 하는 일  : GET /api/hr/position 요청을 받아 positionService.searchPositions 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<PositionResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/hr/position 호출
     * </pre>
     */
    @Operation(summary = "직급·직책 기준 목록 조회 (구분·코드·명칭·사용여부·적용시스템·적용상태·기준일 + 페이징)")
    @GetMapping
    public CommonResponse<PageResponse<PositionResponse>> getPositions(
            @Valid @ModelAttribute PositionSearchRequest condition) {
        log.info("[Controller] PositionController.getPositions request");
        return CommonResponse.ok(positionService.searchPositions(condition));
    }

    /**
     * 메소드명 : checkCode
     * 하는 일  : GET /api/hr/position/code-availability 요청을 받아 positionService.checkCode 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param stdType 쿼리 파라미터
     * @param posCode 쿼리 파라미터
     * @param excludeId 쿼리 파라미터
     * @return 공통 응답(CommonResponse) - AvailabilityResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/hr/position/code-availability 호출
     * </pre>
     */
    @Operation(summary = "기준 코드 사용 가능 여부 확인(구분 + 코드)")
    @GetMapping("/code-availability")
    public CommonResponse<AvailabilityResponse> checkCode(
            @RequestParam @NotNull PositionStandardType stdType,
            @RequestParam @NotBlank @Pattern(regexp = PositionPatterns.CODE) String posCode,
            @RequestParam(required = false) @Positive Long excludeId) {
        log.info("[Controller] PositionController.checkCode request");
        return CommonResponse.ok(positionService.checkCode(stdType, posCode, excludeId));
    }

    /**
     * 메소드명 : exportPositions
     * 하는 일  : GET /api/hr/position/export 요청을 받아 positionService.exportPositions 를 호출해 결과를 파일 다운로드 응답으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 파일 다운로드 응답
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/hr/position/export 호출
     * </pre>
     */
    @Operation(summary = "직급·직책 기준 엑셀 다운로드 (목록과 같은 검색 조건)")
    @GetMapping("/export")
    public ResponseEntity<byte[]> exportPositions(@Valid @ModelAttribute PositionSearchRequest condition) {
        log.info("[Controller] PositionController.exportPositions request");
        return positionExport(condition);
    }

    @PostMapping("/export")
    public ResponseEntity<byte[]> exportPositionsFromBody(@Valid @RequestBody PositionSearchRequest condition) {
        return positionExport(condition);
    }

    private ResponseEntity<byte[]> positionExport(PositionSearchRequest condition) {
        ExportFile file = positionService.exportPositions(condition);
        return ResponseEntity.ok()
                .contentType(XLSX)
                // 공통 SecureFileUtils: 한글 파일명 인코딩 + 헤더 인젝션 방지
                .header(HttpHeaders.CONTENT_DISPOSITION, SecureFileUtils.attachmentHeader(file.fileName()))
                .body(file.content());
    }

    /**
     * 메소드명 : getPosition
     * 하는 일  : GET /api/hr/position/{positionId} 요청을 받아 positionService.getPosition 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param positionId 경로 변수
     * @return 공통 응답(CommonResponse) - PositionResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/hr/position/{positionId} 호출
     * </pre>
     */
    @Operation(summary = "직급·직책 기준 상세 조회")
    @GetMapping("/{positionId}")
    public CommonResponse<PositionResponse> getPosition(@PathVariable @Positive Long positionId) {
        log.info("[Controller] PositionController.getPosition request");
        return CommonResponse.ok(positionService.getPosition(positionId));
    }

    /**
     * 메소드명 : createPosition
     * 하는 일  : POST /api/hr/position 요청을 받아 positionService.createPosition 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - PositionResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/hr/position 호출
     * </pre>
     */
    @Operation(summary = "직급·직책 기준 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<PositionResponse> createPosition(@Valid @RequestBody PositionCreateRequest request) {
        log.info("[Controller] PositionController.createPosition request");
        return CommonResponse.ok(positionService.createPosition(request));
    }

    /**
     * 메소드명 : updatePosition
     * 하는 일  : PUT /api/hr/position/{positionId} 요청을 받아 positionService.updatePosition 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param positionId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - PositionResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/hr/position/{positionId} 호출
     * </pre>
     */
    @Operation(summary = "직급·직책 기준 수정 (version 으로 동시 수정 확인)")
    @PutMapping("/{positionId}")
    public CommonResponse<PositionResponse> updatePosition(@PathVariable @Positive Long positionId,
            @Valid @RequestBody PositionUpdateRequest request) {
        log.info("[Controller] PositionController.updatePosition request");
        return CommonResponse.ok(positionService.updatePosition(positionId, request));
    }

    /**
     * 메소드명 : deletePosition
     * 하는 일  : DELETE /api/hr/position/{positionId} 요청을 받아 positionService.deletePosition 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param positionId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/hr/position/{positionId} 호출
     * </pre>
     */
    @Operation(summary = "직급·직책 기준 삭제 (하위 기준이 없을 때만, version 확인)")
    @DeleteMapping("/{positionId}")
    public CommonResponse<Void> deletePosition(@PathVariable @Positive Long positionId,
            @Valid @RequestBody PositionDeleteRequest request) {
        log.info("[Controller] PositionController.deletePosition request");
        positionService.deletePosition(positionId, request);
        return CommonResponse.ok();
    }

    /**
     * 메소드명 : changeUseStatus
     * 하는 일  : PATCH /api/hr/position/use-status 요청을 받아 positionService.changeUseStatus 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Integer
     * <pre>
     *  [사용처] 화면(프런트)에서 PATCH /api/hr/position/use-status 호출
     * </pre>
     */
    @Operation(summary = "사용여부 일괄 변경")
    @PatchMapping({ "/use-status", "/use" })
    public CommonResponse<Integer> changeUseStatus(@Valid @RequestBody PositionUseStatusRequest request) {
        log.info("[Controller] PositionController.changeUseStatus request");
        return CommonResponse.ok(positionService.changeUseStatus(request));
    }

    /**
     * 메소드명 : saveSortOrder
     * 하는 일  : PUT /api/hr/position/sort-order 요청을 받아 positionService.saveSortOrder 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - Integer
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/hr/position/sort-order 호출
     * </pre>
     */
    @Operation(summary = "정렬순서 일괄 저장 (같은 구분, 각 건 version 확인)")
    @PatchMapping("/order")
    public CommonResponse<Integer> changeOrder(@Valid @RequestBody PositionSortOrderRequest request) {
        return CommonResponse.ok(positionService.saveSortOrder(request));
    }

    @PutMapping("/sort-order")
    public CommonResponse<Integer> saveSortOrder(@Valid @RequestBody PositionSortOrderRequest request) {
        log.info("[Controller] PositionController.saveSortOrder request");
        return CommonResponse.ok(positionService.saveSortOrder(request));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 직급·직책 기준 REST API 9개(목록·상세·코드중복·엑셀·등록·수정·삭제·사용여부·정렬순서).
 * - 데이터 흐름 : HTTP 요청 → Security(인증·CSRF) → @Valid → Service(관리자 확인·업무 규칙) → CommonResponse(JSON).
 * - 변경이력 조회는 사유·변경 전후 스냅샷과 기간·페이징을 제공한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) HTTP 메서드 의미 : 일괄 사용여부는 부분 변경이라 PATCH, 정렬 일괄 저장은 전체 교체 성격이라 PUT 으로 구분했다.
 * 2) 본문 있는 DELETE : 삭제도 사유·version 이 필요하면 @RequestBody 로 받는다(경로에는 PK 만).
 * ============================================================================
 */
