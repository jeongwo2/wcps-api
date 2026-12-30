package com.ruda.wcp.module.adminportal.contentadmin.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.module.adminportal.AdminPortalErrorCode;
import com.ruda.wcp.module.adminportal.contentadmin.dto.ContentDtos;
import com.ruda.wcp.module.adminportal.contentadmin.mapper.FaqMapper;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.contentadmin.service.FaqService
 * 프로그램 목적: FAQ(자주 묻는 질문)를 관리자가 등록·수정·삭제하고 사용자가 분류·검색으로 조회한다.
 *  - 업무 설명: 사용자 조회(portal)는 로그인한 누구나 가능하고, 상세를 열면 조회수가 1 오른다. 관리(admin)는 최고관리자만 가능하며 삭제는 논리 삭제다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록(분류·검색)  2) 상세(조회수 증가)  3) 등록·수정·삭제(관리자)
 * 코딩 순서 : ① 권한 확인(관리자 또는 로그인) → ② 조회·검증 → ③ 저장 → ④ 응답 변환
 *  - 책임      : FAQ 업무 규칙 (SQL 은 FaqMapper)
 *  - 허용 의존 : global, module.adminportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class FaqService {

    private final FaqMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final CurrentUserProvider currentUserProvider;

    /**
     * 메소드명 : getFaqs
     * 하는 일  : FAQ 목록(질문 중심, 답변 제외)을 분류·검색어로 조회한다. 로그인 사용자 누구나 조회할 수 있다.
     * <pre>[사용처] PortalContentController.getFaqs, AdminContentController.getFaqs</pre>
     */
    public PageResponse<ContentDtos.Faq> getFaqs(ContentDtos.FaqSearch condition) {
        currentUserProvider.getLoginId();
        long total = mapper.count(condition);
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        return PageResponse.of(mapper.selectList(condition).stream().map(row -> ContentDtos.Faq.from(row, false)).toList(), total, condition);
    }

    /** 현재 공개 중인 FAQ의 분류별 건수. 검색어가 있으면 해당 결과만 센다. */
    public ContentDtos.FaqCategories getCategories(String keyword) {
        currentUserProvider.getLoginId();
        List<ContentDtos.FaqCategory> categories = mapper.selectCategories(StringUtils.toLikePattern(keyword)).stream()
                .map(row -> new ContentDtos.FaqCategory(row.getString("categoryCode"), row.getString("codeName"), row.getLong("faqCount")))
                .toList();
        return new ContentDtos.FaqCategories(categories, categories.stream().mapToLong(ContentDtos.FaqCategory::count).sum());
    }

    /** 현행 저장소의 누적 조회수를 기준으로 TOP 목록을 제공한다. */
    public List<ContentDtos.FaqTop> getTop(int size) {
        currentUserProvider.getLoginId();
        return mapper.selectTop(size).stream()
                .map(row -> new ContentDtos.FaqTop(row.getLong("faqId"), row.getString("question"), row.getString("categoryCode"), row.getInt("viewCnt", 0)))
                .toList();
    }

    /** 질문을 우선하는 자동완성. 검색어 통계 테이블은 아직 없어 인기 검색어는 비운다. */
    public ContentDtos.FaqSuggestions getSuggestions(String keyword) {
        currentUserProvider.getLoginId();
        List<ContentDtos.FaqSuggestion> items = mapper.selectSuggestions(StringUtils.toLikePattern(keyword)).stream()
                .map(row -> new ContentDtos.FaqSuggestion(row.getLong("faqId"), row.getString("question"), row.getString("matchType")))
                .toList();
        return new ContentDtos.FaqSuggestions(items, List.of());
    }

    /**
     * 메소드명 : getFaqsAdmin
     * 하는 일  : 관리 화면용 FAQ 목록. 최고관리자만 조회한다(내용은 사용자 목록과 같다).
     * <pre>[사용처] AdminContentController.getFaqs</pre>
     */
    public PageResponse<ContentDtos.Faq> getFaqsAdmin(ContentDtos.FaqSearch condition) {
        administratorChecker.requireAdministrator();
        return getFaqs(condition);
    }

    /**
     * 메소드명 : getFaqAdmin
     * 하는 일  : 관리 화면용 FAQ 상세(조회수 증가 없음). 최고관리자만 조회한다.
     * <pre>[사용처] AdminContentController.getFaq</pre>
     */
    @Transactional
    public ContentDtos.Faq getFaqAdmin(Long faqId) {
        administratorChecker.requireAdministrator();
        return getFaq(faqId, false);
    }

    /**
     * 메소드명 : getFaq
     * 하는 일  : FAQ 상세(답변 포함)를 조회한다. 사용자 조회에서는 조회수를 1 올린다.
     * @param countView 조회수를 올릴지 여부(관리자 화면 조회는 올리지 않는다)
     * @throws BusinessException ADP_007 없음
     * <pre>[사용처] PortalContentController.getFaq, AdminContentController.getFaq</pre>
     */
    @Transactional // 조회수 증가(UPDATE)가 있을 수 있어 쓰기 트랜잭션이 필요하다
    public ContentDtos.Faq getFaq(Long faqId, boolean countView) {
        currentUserProvider.getLoginId();
        if (countView) {
            mapper.increaseViews(faqId);
        }
        return ContentDtos.Faq.from(findOrThrow(faqId), true);
    }

    /**
     * 메소드명 : createFaq
     * 하는 일  : FAQ 를 등록한다(최고관리자).
     * <pre>[사용처] AdminContentController.createFaq</pre>
     */
    @Transactional
    public ContentDtos.Faq createFaq(ContentDtos.FaqSave request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap values = values(request, loginId);
        mapper.insert(values);
        return ContentDtos.Faq.from(findOrThrow(values.getLong("faqId")), true);
    }

    /**
     * 메소드명 : updateFaq
     * 하는 일  : FAQ 를 수정한다(최고관리자).
     * @throws BusinessException ADP_007 없음
     * <pre>[사용처] AdminContentController.updateFaq</pre>
     */
    @Transactional
    public ContentDtos.Faq updateFaq(Long faqId, ContentDtos.FaqSave request) {
        String loginId = administratorChecker.requireAdministrator();
        if (mapper.update(values(request, loginId).set("faqId", faqId)) == 0) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        return ContentDtos.Faq.from(findOrThrow(faqId), true);
    }

    /**
     * 메소드명 : deleteFaq
     * 하는 일  : FAQ 를 삭제(사용 안 함 처리)한다(최고관리자).
     * @throws BusinessException ADP_007 없음
     * <pre>[사용처] AdminContentController.deleteFaq</pre>
     */
    @Transactional
    public void deleteFaq(Long faqId) {
        String loginId = administratorChecker.requireAdministrator();
        if (mapper.disable(faqId, loginId) == 0) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
    }

    /**
     * 메소드명 : findOrThrow
     * 하는 일  : FAQ 1건을 조회하고 없으면 예외를 던진다.
     * @param faqId FAQ PK
     * @return FAQ 행
     * @throws BusinessException CONTENT_NOT_FOUND
     * <pre>
     *  [사용처] FAQ 수정·삭제
     * </pre>
     */
    private CamelHashMap findOrThrow(Long faqId) {
        CamelHashMap row = mapper.selectOne(faqId);
        if (row == null) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        return row;
    }

    /**
     * 메소드명 : values
     * 하는 일  : FAQ 저장 요청을 쿼리 파라미터 맵으로 바꾼다. 질문·답변은 공백을 제거하고 정렬 순서가 없으면 0 으로 한다.
     * @param request FAQ 저장 요청
     * @param loginId 수행자 로그인 ID
     * @return 쿼리 파라미터
     * <pre>
     *  [사용처] FAQ 등록·수정
     * </pre>
     */
    private CamelHashMap values(ContentDtos.FaqSave request, String loginId) {
        return new CamelHashMap().set("categoryCode", request.category()).set("question", request.question().trim())
                .set("answer", request.answer().trim()).set("sortOrdr", request.sortOrder() == null ? 0 : request.sortOrder())
                .set("loginId", loginId);
    }
}

/* ============================================================================
 * [코드 리뷰] FAQ 서비스. 데이터 흐름: 조회 = 로그인 확인 → 건수 → 목록 → DTO / 변경 = 최고관리자 확인 → 저장 → 응답.
 * - 보안 관련: 관리 기능 서버 인가, 본문은 일반 텍스트로만 저장·표시(XSS 방어는 화면 textContent) → SonarQube·ZAP 점검 대상.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 한 서비스·두 얼굴: 같은 FAQ 를 사용자는 읽기만, 관리자는 변경까지 한다. 조회 권한과 변경 권한을 메서드마다 다르게 확인한다.
 * 2) 목록에서 답변 제외: 답변이 길 수 있어 목록은 질문 위주로 내려 주고, 펼칠 때 상세로 한 건만 가져온다.
 * ============================================================================
 */
