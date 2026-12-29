package com.ruda.wcp.module.master.category.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.master.category.CategoryErrorCode;
import com.ruda.wcp.module.master.category.dto.request.CategorySaveRequest;
import com.ruda.wcp.module.master.category.dto.response.CategoryResponse;
import com.ruda.wcp.module.master.category.mapper.CategoryMapper;
import com.ruda.wcp.module.master.category.model.Category;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.category.service.CategoryService
 * 프로그램 목적: 공통 분류체계(트리) 조회·등록·수정·삭제
 *  - 업무 설명: 최고관리자만 접근한다. 상위 지정 시 순환을 막고, 하위가 있는 분류는 삭제할 수 없다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    /** 순환 검사에서 상위를 거슬러 올라가는 최대 단계 (비정상 데이터로 무한 반복하지 않게) */
    private static final int MAX_DEPTH = 50;

    private final CategoryMapper categoryMapper;
    private final AdministratorChecker administratorChecker;

    /** 트리 화면은 전체 구조가 필요해 페이징 없이 전체 분류를 돌려준다(건수 상한은 SQL LIMIT) */
    public List<CategoryResponse> getCategories() {
        administratorChecker.requireAdministrator();
        return categoryMapper.selectCategoryList().stream().map(CategoryResponse::from).toList();
    }

    /**
     * 메소드명 : createCategory
     * 하는 일  : 분류를 등록한다. 분류 코드 필수와 중복을 확인한다.
     * @param request 분류 등록 요청
     * @return 등록된 분류 요약
     * @throws BusinessException COM_400, CATEGORY_DUPLICATED, COM_403
     * <pre>
     *  [사용처] CategoryController.createCategory
     * </pre>
     */
    @Transactional
    public CategoryResponse createCategory(CategorySaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (StringUtils.isBlank(request.getCategoryCode())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (categoryMapper.selectCategoryByCode(request.getCategoryCode()) != null) {
            throw new BusinessException(CategoryErrorCode.CATEGORY_DUPLICATED);
        }
        Category category = toModel(null, request);
        category.setCategoryCode(request.getCategoryCode());
        category.markCreatedBy(loginId);
        categoryMapper.insertCategory(category);
        log.info("[분류] 등록 완료: categoryId={}", category.getCategoryId());
        return findSummary(category.getCategoryId());
    }

    /**
     * 메소드명 : updateCategory
     * 하는 일  : 분류를 수정한다. 분류 코드는 업무 키라 변경하지 않는다.
     * @param categoryId 분류 PK
     * @param request 분류 수정 요청
     * @return 수정된 분류 요약
     * @throws BusinessException CATEGORY_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] CategoryController.updateCategory
     * </pre>
     */
    @Transactional
    public CategoryResponse updateCategory(Long categoryId, CategorySaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findCategory(categoryId);
        Category category = toModel(categoryId, request);
        category.markUpdatedBy(loginId);
        categoryMapper.updateCategory(category); // 분류 코드는 업무 키라 변경하지 않는다
        log.info("[분류] 수정 완료: categoryId={}", categoryId);
        return findSummary(categoryId);
    }

    /**
     * 메소드명 : deleteCategory
     * 하는 일  : 분류를 삭제한다. 하위 분류가 있으면 삭제할 수 없다.
     * @param categoryId 분류 PK
     * @throws BusinessException CATEGORY_NOT_FOUND, CATEGORY_HAS_CHILDREN, COM_403
     * <pre>
     *  [사용처] CategoryController.deleteCategory
     * </pre>
     */
    @Transactional
    public void deleteCategory(Long categoryId) {
        administratorChecker.requireAdministrator();
        findCategory(categoryId);
        if (categoryMapper.countChildren(categoryId) > 0) {
            throw new BusinessException(CategoryErrorCode.CATEGORY_HAS_CHILDREN);
        }
        categoryMapper.deleteCategory(categoryId);
        log.info("[분류] 삭제 완료: categoryId={}", categoryId);
    }

    /** 요청을 모델로 바꾸며 상위 분류 존재·순환 여부를 검사한다 */
    private Category toModel(Long categoryId, CategorySaveRequest request) {
        Long parentId = null;
        if (StringUtils.isNotBlank(request.getParentCode())) {
            Category parent = categoryMapper.selectCategoryByCode(request.getParentCode());
            if (parent == null) {
                throw new BusinessException(CategoryErrorCode.PARENT_NOT_FOUND);
            }
            requireNoCycle(categoryId, parent);
            parentId = parent.getCategoryId();
        }
        Category category = new Category();
        category.setCategoryId(categoryId);
        category.setParentCategoryId(parentId);
        category.setCategoryNm(request.getCategoryNm());
        category.setSortOrdr(request.getSortOrdr());
        category.setUseYn(request.getUseYn());
        return category;
    }

    /** 상위를 따라 올라가다 자기 자신을 만나면 순환이다 */
    private void requireNoCycle(Long categoryId, Category parent) {
        if (categoryId == null) {
            return;
        }
        Set<Long> seen = new HashSet<>();
        Category cursor = parent;
        for (int depth = 0; cursor != null && depth < MAX_DEPTH; depth++) {
            if (categoryId.equals(cursor.getCategoryId()) || !seen.add(cursor.getCategoryId())) {
                throw new BusinessException(CategoryErrorCode.CATEGORY_CYCLE);
            }
            cursor = cursor.getParentCategoryId() == null ? null : categoryMapper.selectCategory(cursor.getParentCategoryId());
        }
    }

    /**
     * 메소드명 : findCategory
     * 하는 일  : 분류 1건을 조회하고 없으면 예외를 던진다.
     * @param categoryId 분류 PK
     * @return 분류
     * @throws BusinessException CATEGORY_NOT_FOUND
     * <pre>
     *  [사용처] update·delete
     * </pre>
     */
    private Category findCategory(Long categoryId) {
        Category category = categoryMapper.selectCategory(categoryId);
        if (category == null) {
            throw new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND);
        }
        return category;
    }

    /**
     * 메소드명 : findSummary
     * 하는 일  : 분류 요약(상위 분류명 등 조인 값 포함)을 조회해 응답으로 변환한다.
     * @param categoryId 분류 PK
     * @return 분류 요약
     * @throws BusinessException CATEGORY_NOT_FOUND
     * <pre>
     *  [사용처] create·update 후 응답 조립
     * </pre>
     */
    private CategoryResponse findSummary(Long categoryId) {
        CamelHashMap row = categoryMapper.selectCategorySummary(categoryId);
        if (row == null) {
            throw new BusinessException(CategoryErrorCode.CATEGORY_NOT_FOUND);
        }
        return CategoryResponse.from(row);
    }
}

/* ============================================================================
 * [코드 리뷰] 공통 분류체계 서비스. 데이터 흐름: 관리자 확인 → 상위 지정 시 순환 검사(requireNoCycle) → 저장 / 삭제는 하위가 없을 때만.
 * - 트리 구조라 상위를 자기 하위로 바꾸면 무한 순환이 생기므로 저장 전에 requireNoCycle 로 검사한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 트리 순환: A 의 상위를 A 의 자손으로 지정하면 루트에 도달할 수 없다. 저장 전에 조상 목록으로 검사한다.
 * 2) 삭제 제한: 하위 항목이 있으면 지우지 않아 고아 데이터를 만들지 않는다.
 * ============================================================================
 */
