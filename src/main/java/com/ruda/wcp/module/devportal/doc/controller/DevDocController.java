package com.ruda.wcp.module.devportal.doc.controller;

import lombok.extern.slf4j.Slf4j;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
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
import com.ruda.wcp.module.devportal.doc.dto.DevDocResponse;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSaveRequest;
import com.ruda.wcp.module.devportal.doc.dto.DevDocSearchRequest;
import com.ruda.wcp.module.devportal.doc.service.DevDocService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.doc.controller.DevDocController
 * 프로그램 목적: 개발 문서 카탈로그(기능·화면 명세, 인터페이스 명세, 공통 UI·모듈 예제, 가이드) REST API(/api/dev/docs) 요청을 Service 로 전달한다.
 *  - 책임      : 요청 검증과 응답 변환만 한다. 개발자·최고관리자 인가는 Service 가 판단한다.
 *  - 사용처    : DVP_FUNC_DOC, DVP_IF_DOC, DVP_UI_KIT, DVP_GUIDE 화면 (유형 type 으로 구분)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "개발자 포털 - 개발 문서")
@Slf4j
@RestController // JSON 응답 Controller
@RequestMapping("/api/dev/docs")
@Validated // @PathVariable 제약 검증 활성화
@RequiredArgsConstructor // final 필드 생성자 주입
public class DevDocController {

    private final DevDocService devDocService;

    /**
     * 메소드명 : getDocs
     * 하는 일  : GET /api/dev/docs 요청을 받아 devDocService.getDocs 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param condition 검색 조건(쿼리 파라미터)
     * @return 공통 응답(CommonResponse) - PageResponse<DevDocResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/docs 호출
     * </pre>
     */
    @Operation(summary = "개발 문서 목록(유형 FUNC·IF·UI_KIT·GUIDE, 검색어: 코드·제목·요약·화면·API·테이블)")
    @GetMapping
    public CommonResponse<PageResponse<DevDocResponse>> getDocs(@Valid @ModelAttribute DevDocSearchRequest condition) {
        log.info("[Controller] DevDocController.getDocs request");
        return CommonResponse.ok(devDocService.getDocs(condition));
    }

    /**
     * 메소드명 : getDoc
     * 하는 일  : GET /api/dev/docs/{docId} 요청을 받아 devDocService.getDoc 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param docId 경로 변수
     * @return 공통 응답(CommonResponse) - DevDocResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/dev/docs/{docId} 호출
     * </pre>
     */
    @Operation(summary = "개발 문서 상세(본문 포함)")
    @GetMapping("/{docId}")
    public CommonResponse<DevDocResponse> getDoc(@PathVariable @Positive Long docId) {
        log.info("[Controller] DevDocController.getDoc request");
        return CommonResponse.ok(devDocService.getDoc(docId));
    }

    /**
     * 메소드명 : createDoc
     * 하는 일  : POST /api/dev/docs 요청을 받아 devDocService.createDoc 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DevDocResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/dev/docs 호출
     * </pre>
     */
    @Operation(summary = "개발 문서 등록(최고관리자)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<DevDocResponse> createDoc(@Valid @RequestBody DevDocSaveRequest request) {
        log.info("[Controller] DevDocController.createDoc request");
        return CommonResponse.ok(devDocService.createDoc(request));
    }

    /**
     * 메소드명 : updateDoc
     * 하는 일  : PUT /api/dev/docs/{docId} 요청을 받아 devDocService.updateDoc 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param docId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - DevDocResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/dev/docs/{docId} 호출
     * </pre>
     */
    @Operation(summary = "개발 문서 수정(최고관리자, 유형·코드 변경 불가)")
    @PutMapping("/{docId}")
    public CommonResponse<DevDocResponse> updateDoc(@PathVariable @Positive Long docId, @Valid @RequestBody DevDocSaveRequest request) {
        log.info("[Controller] DevDocController.updateDoc request");
        return CommonResponse.ok(devDocService.updateDoc(docId, request));
    }

    /**
     * 메소드명 : deleteDoc
     * 하는 일  : DELETE /api/dev/docs/{docId} 요청을 받아 devDocService.deleteDoc 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param docId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/dev/docs/{docId} 호출
     * </pre>
     */
    @Operation(summary = "개발 문서 삭제(최고관리자, 논리 삭제)")
    @DeleteMapping("/{docId}")
    public CommonResponse<Void> deleteDoc(@PathVariable @Positive Long docId) {
        log.info("[Controller] DevDocController.deleteDoc request");
        devDocService.deleteDoc(docId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 개발 문서 컨트롤러. 데이터 흐름: 요청 → 검증 → DevDocService → CommonResponse.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 한 API 로 여러 화면: 문서 유형(type)만 다르고 구조가 같아 하나의 API 와 테이블로 기능 명세·인터페이스 명세·가이드를 모두 다룬다.
 * 2) 수정 시 유형·코드 고정: 다른 문서가 이 코드를 참조할 수 있어 식별 값은 바꾸지 못하게 한다.
 * ============================================================================
 */
