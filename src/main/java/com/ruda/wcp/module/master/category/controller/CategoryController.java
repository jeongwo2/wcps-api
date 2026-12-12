package com.ruda.wcp.module.master.category.controller;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ruda.wcp.global.response.CommonResponse;
import com.ruda.wcp.module.master.category.dto.request.CategorySaveRequest;
import com.ruda.wcp.module.master.category.dto.response.CategoryResponse;
import com.ruda.wcp.module.master.category.service.CategoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.category.controller.CategoryController
 * 프로그램 목적: 공통 분류체계 REST API (/api/master/categories)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Tag(name = "공통 분류체계")
@Slf4j
@RestController
@RequestMapping("/api/master/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * 메소드명 : getCategories
     * 하는 일  : GET /api/master/categories 요청을 받아 categoryService.getCategories 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @return 공통 응답(CommonResponse) - List<CategoryResponse>
     * <pre>
     *  [사용처] 화면(프런트)에서 GET /api/master/categories 호출
     * </pre>
     */
    @Operation(summary = "분류 전체 조회 (트리 구성용, 페이징 없음)")
    @GetMapping
    public CommonResponse<List<CategoryResponse>> getCategories() {
        log.info("[Controller] CategoryController.getCategories request");
        return CommonResponse.ok(categoryService.getCategories());
    }

    /**
     * 메소드명 : createCategory
     * 하는 일  : POST /api/master/categories 요청을 받아 categoryService.createCategory 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - CategoryResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 POST /api/master/categories 호출
     * </pre>
     */
    @Operation(summary = "분류 등록")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommonResponse<CategoryResponse> createCategory(@Valid @RequestBody CategorySaveRequest request) {
        log.info("[Controller] CategoryController.createCategory request");
        return CommonResponse.ok(categoryService.createCategory(request));
    }

    /**
     * 메소드명 : updateCategory
     * 하는 일  : PUT /api/master/categories/{categoryId} 요청을 받아 categoryService.updateCategory 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param categoryId 경로 변수
     * @param request 요청 본문(Bean Validation 검증 대상)
     * @return 공통 응답(CommonResponse) - CategoryResponse
     * <pre>
     *  [사용처] 화면(프런트)에서 PUT /api/master/categories/{categoryId} 호출
     * </pre>
     */
    @Operation(summary = "분류 수정")
    @PutMapping("/{categoryId}")
    public CommonResponse<CategoryResponse> updateCategory(@PathVariable @Positive Long categoryId, @Valid @RequestBody CategorySaveRequest request) {
        log.info("[Controller] CategoryController.updateCategory request");
        return CommonResponse.ok(categoryService.updateCategory(categoryId, request));
    }

    /**
     * 메소드명 : deleteCategory
     * 하는 일  : DELETE /api/master/categories/{categoryId} 요청을 받아 categoryService.deleteCategory 를 호출해 결과를 공통 응답(CommonResponse)으로 돌려준다.
     * @param categoryId 경로 변수
     * @return 공통 응답(CommonResponse) - Void
     * <pre>
     *  [사용처] 화면(프런트)에서 DELETE /api/master/categories/{categoryId} 호출
     * </pre>
     */
    @Operation(summary = "분류 삭제 (하위 분류가 없을 때만)")
    @DeleteMapping("/{categoryId}")
    public CommonResponse<Void> deleteCategory(@PathVariable @Positive Long categoryId) {
        log.info("[Controller] CategoryController.deleteCategory request");
        categoryService.deleteCategory(categoryId);
        return CommonResponse.ok();
    }
}

/* ============================================================================
 * [코드 리뷰] 분류체계 컨트롤러(/api/master/categories). 트리 조회·등록·수정·삭제.
 * - 사용처: 공통 분류 관리 화면. 인가(관리자·작성자·소유자)는 Service 가 서버에서 판단한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 컨트롤러는 얇게: 요청 검증(@Valid·@Positive)과 응답 변환만 하고 업무 판단은 Service 에 둔다.
 * 2) @Valid 와 서버 검증: 화면 검증이 있어도 서버에서 Bean Validation 으로 다시 검사한다(우회 방지).
 * ============================================================================
 */
