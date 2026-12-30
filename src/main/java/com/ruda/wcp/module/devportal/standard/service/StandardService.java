package com.ruda.wcp.module.devportal.standard.service;

import java.time.LocalDate;
import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.devportal.DevPortalErrorCode;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.ColumnUsage;
import com.ruda.wcp.module.devportal.catalog.service.DbCatalogService;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardRequestSaveRequest;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardReviewRequest;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardSearchRequest;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardReviewQuery;
import com.ruda.wcp.module.devportal.standard.dto.response.StandardResponses;
import com.ruda.wcp.module.devportal.standard.dto.response.StandardReviewViews;
import com.ruda.wcp.module.devportal.standard.mapper.StandardMapper;
import com.ruda.wcp.module.devportal.support.service.DeveloperChecker;
import com.ruda.wcp.module.devportal.support.dto.DevPage;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardRequestSearch;
import com.ruda.wcp.module.devportal.work.mapper.DevWorkMapper;

import lombok.RequiredArgsConstructor;
import com.ruda.wcp.global.security.UserIdResolver;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.standard.service.StandardService
 * 프로그램 목적: 개발자 포털 "데이터 표준 조회"(DVP_STD_INQ)와 "내 표준 신청 목록"(DVP_STD_REQ), 업무 담당자 검토를 처리한다.
 *  - 업무 설명: 표준 용어·단어·도메인·코드를 조회하고, 없는 용어·도메인은 등록 신청한다. 표준 담당자 또는 최고관리자가 승인하면 표준으로 등록되고,
 *               보완 요청이면 신청자에게 "표준 신청 보완" 할 일이 생기며 수정해 다시 신청할 수 있다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 표준 조회(용어·단어·도메인·코드·사용처)  2) 신청·재신청·내 신청 목록  3) 검토(승인·보완 요청·반려)
 * 코딩 순서 : ① 권한 확인 → ② 입력·중복 검증 → ③ 행 잠금 조회(검토) → ④ 상태 전이 → ⑤ 승인 시 표준 등록, 보완 시 할 일 등록
 *  - 상태 전이 : REQUESTED →(승인) APPROVED / →(보완 요청) SUPPLEMENT →(수정·재신청) REQUESTED / →(반려) REJECTED →(재신청) REQUESTED
 *  - 책임      : 표준 신청·검토 업무 규칙 (SQL 은 StandardMapper)
 *  - 허용 의존 : global, module.devportal 내부(할 일은 DevWorkMapper)
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.28  검토 탭 목록·요약·상세에 동일한 담당 범위 적용
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class StandardService {

    private static final String TYPE_TERM = "TERM";
    private static final String TYPE_DOMAIN = "DOMAIN";
    private static final String STATUS_REQUESTED = "REQUESTED";
    private static final String STATUS_SUPPLEMENT = "SUPPLEMENT";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final String DECISION_APPROVE = "APPROVE";
    private static final String DECISION_SUPPLEMENT = "SUPPLEMENT";
    private static final String TASK_STD_SUPPLEMENT = "STD_SUPPLEMENT";
    /** 보완 요청 시 신청자에게 주는 보완 기한(일). */
    private static final int SUPPLEMENT_DUE_DAYS = 7;
    /** 보완 할 일의 참조 문자열 접두어. 예: STD-910202 */
    private static final String REF_PREFIX = "STD-";

    private final StandardMapper mapper;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)
    private final DevWorkMapper workMapper;
    private final DeveloperChecker developerChecker;
    private final DbCatalogService dbCatalogService;

    // ------------------------------------------------------------------------
    // [조회] 용어 · 단어 · 도메인 · 코드 · 사용처
    // ------------------------------------------------------------------------

    /** 표준 용어 목록(검색어: 용어·컬럼명·정의). */
    public PageResponse<StandardResponses.Term> getTerms(StandardSearchRequest condition) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        return page(condition, mapper.countTerms(condition), () -> mapper.selectTerms(condition), StandardResponses.Term::from);
    }

    /** 표준 단어 목록(검색어: 단어·영문명·약어). */
    public PageResponse<StandardResponses.Word> getWords(StandardSearchRequest condition) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        return page(condition, mapper.countWords(condition), () -> mapper.selectWords(condition), StandardResponses.Word::from);
    }

    /** 표준 도메인 목록(검색어: 도메인명·설명). */
    public PageResponse<StandardResponses.Domain> getDomains(StandardSearchRequest condition) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        return page(condition, mapper.countDomains(condition), () -> mapper.selectDomains(condition), StandardResponses.Domain::from);
    }

    /** 표준 코드 목록(공통코드 그룹·상세). */
    public PageResponse<StandardResponses.Code> getCodes(StandardSearchRequest condition) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        return page(condition, mapper.countCodes(condition), () -> mapper.selectCodes(condition), StandardResponses.Code::from);
    }

    /**
     * 메소드명 : getTermUsages
     * 하는 일  : 표준 용어의 사용처(같은 컬럼명을 가진 테이블)를 DB 메타데이터에서 찾는다.
     * @throws BusinessException COM_404 용어 없음
     * <pre>[사용처] StandardController.getTermUsages</pre>
     */
    public List<ColumnUsage> getTermUsages(Long termId) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        CamelHashMap term = mapper.selectTerm(termId);
        if (term == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return dbCatalogService.findColumnUsages(term.getString("termEng"));
    }

    /** 등록된 조합만 순서대로 반환하며 기존 용어를 임의로 분해하지 않는다. */
    public List<StandardResponses.Word> getTermWords(Long termId) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        if (mapper.selectTerm(termId) == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        return mapper.selectTermWords(termId).stream().map(StandardResponses.Word::from).toList();
    }

    // ------------------------------------------------------------------------
    // [신청] 등록 · 재신청 · 내 신청 목록
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : createRequest
     * 하는 일  : 미등록 용어·도메인의 등록을 신청한다. 이미 등록되었거나 진행 중인 신청과 같은 이름이면 거부한다.
     * @throws BusinessException DVP_003 중복, DVP_004 도메인 없음
     * <pre>[사용처] StandardController.createRequest</pre>
     */
    @Transactional
    public StandardResponses.Request createRequest(StandardRequestSaveRequest request) {
        String loginId = developerChecker.requireDeveloper("DVP_STD_INQ");
        Long userId = userIdResolver.requireUserId(loginId);
        validateRequest(request, 0L);
        CamelHashMap values = requestValues(request, loginId).set("requesterId", userId);
        mapper.insertRequest(values);
        return StandardResponses.Request.from(findMine(userId, values.getLong("reqId")));
    }

    /**
     * 메소드명 : resubmitRequest
     * 하는 일  : 보완 요청·반려된 내 신청을 수정해 다시 신청한다(상태 REQUESTED). 보완 할 일은 완료 처리한다.
     * @throws BusinessException DVP_005 신청 없음(남의 신청 포함), DVP_006 수정 불가 상태
     * <pre>[사용처] StandardController.resubmitRequest</pre>
     */
    @Transactional
    public StandardResponses.Request resubmitRequest(Long reqId, StandardRequestSaveRequest request) {
        String loginId = developerChecker.requireDeveloper("DVP_STD_INQ");
        Long userId = userIdResolver.requireUserId(loginId);
        CamelHashMap current = mapper.lockRequest(reqId);
        if (current == null || !userId.equals(current.getLong("requesterId"))) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_FOUND); // 남의 신청은 존재 여부를 알리지 않는다
        }
        String status = current.getString("statusCode");
        if (!STATUS_SUPPLEMENT.equals(status) && !STATUS_REJECTED.equals(status)) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_EDITABLE);
        }
        validateRequest(request, reqId);
        CamelHashMap values = requestValues(request, loginId).set("reqId", reqId).set("requesterId", userId);
        if (mapper.resubmitRequest(values) == 0) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_EDITABLE);
        }
        workMapper.completeSupplementTask(userId, REF_PREFIX + reqId, loginId);
        return StandardResponses.Request.from(findMine(userId, reqId));
    }

    /**
     * 메소드명 : getMyRequests
     * 하는 일  : 내 표준 신청 목록(검토 의견·상태 포함)을 최근순으로 반환한다.
     * @param status 상태 필터(없으면 전체)
     * <pre>[사용처] StandardController.getMyRequests</pre>
     */
    public List<StandardResponses.Request> getMyRequests(String status) {
        String loginId = developerChecker.requireDeveloper("DVP_STD_INQ");
        return mapper.selectMyRequests(userIdResolver.requireUserId(loginId), StringUtils.trimToNull(status)).stream()
                .map(StandardResponses.Request::from).toList();
    }

    /** [2 단계] 요청의 검색 조건은 로그인 사용자의 신청 범위 안에서만 적용한다. */
    public DevPage<StandardResponses.Request> getOwnedRequests(StandardRequestSearch query) {
        String loginId = developerChecker.requireDeveloper("DVP_STD_INQ");
        if (query.getTo() != null && (query.getTo().getYear() > 9999 || query.getFrom() != null
                && query.getFrom().isAfter(query.getTo()))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        Long userId = userIdResolver.requireUserId(loginId);
        long count = mapper.countOwnedRequests(userId, query);
        List<StandardResponses.Request> rows = count <= query.getOffset() ? List.of()
                : mapper.selectOwnedRequests(userId, query).stream().map(StandardResponses.Request::from).toList();
        return new DevPage<>(rows, count);
    }

    public StandardResponses.RequestSummary getOwnedRequestSummary() {
        String loginId = developerChecker.requireDeveloper("DVP_STD_INQ");
        var rows = mapper.countOwnedByStatus(userIdResolver.requireUserId(loginId));
        long pending = 0;
        long reviewing = 0;
        long supplements = 0;
        long approved = 0;
        long rejected = 0;
        long total = 0;
        for (CamelHashMap row : rows) {
            long count = row.getLong("statusCount");
            total += count;
            switch (row.getString("statusCode")) {
                case STATUS_REQUESTED -> {
                    reviewing = row.getLong("assignedCount");
                    pending = count - reviewing;
                }
                case STATUS_SUPPLEMENT -> supplements = count;
                case STATUS_APPROVED -> approved = count;
                case STATUS_REJECTED -> rejected = count;
                default -> { }
            }
        }
        return new StandardResponses.RequestSummary(pending, reviewing, supplements, approved, rejected, total);
    }

    public StandardResponses.Request getMyRequest(Long id) {
        String loginId = developerChecker.requireDeveloper("DVP_STD_INQ");
        return StandardResponses.Request.from(findMine(userIdResolver.requireUserId(loginId), id));
    }

    public StandardResponses.Suggestion suggest(String koreanName, String type) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        String normalized = java.text.Normalizer.normalize(koreanName, java.text.Normalizer.Form.NFKC).strip();
        if (normalized.isEmpty() || normalized.length() > 100) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<String> parts = List.of(normalized.split("(?U)\\s+"));
        if (parts.size() > 16) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        var dictionary = new java.util.HashMap<String, StandardResponses.Word>();
        var words = new java.util.ArrayList<StandardResponses.Word>();
        var unknown = new java.util.ArrayList<String>();
        for (CamelHashMap row : mapper.selectWordsByNames(parts.stream().distinct().toList())) {
            var word = StandardResponses.Word.from(row);
            dictionary.putIfAbsent(word.name(), word);
        }
        for (String part : parts) {
            var word = dictionary.get(part);
            if (word == null) {
                unknown.add(part);
            } else {
                words.add(word);
            }
        }
        String abbreviation = unknown.isEmpty() && words.stream().noneMatch(word -> StringUtils.isBlank(word.abbr()))
                ? words.stream().map(StandardResponses.Word::abbr).collect(java.util.stream.Collectors.joining("_")) : null;
        boolean duplicate = "WORD".equals(type) ? dictionary.containsKey(normalized)
                : mapper.countStandardByName(type, normalized, abbreviation) > 0;
        return new StandardResponses.Suggestion(words, unknown, abbreviation, duplicate);
    }

    public StandardResponses.Term getTerm(Long id) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        CamelHashMap row = mapper.selectTerm(id);
        if (row == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return StandardResponses.Term.from(row);
    }

    public StandardResponses.Domain getDomain(Long id) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        CamelHashMap row = mapper.selectDomain(id);
        if (row == null) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        return StandardResponses.Domain.from(row);
    }

    public List<StandardResponses.Code> getCodeGroup(String group) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        return mapper.selectCodeGroup(group).stream().map(StandardResponses.Code::from).toList();
    }

    /** 검토 탭에는 개발자 역할과 별개인 표준 담당 역할과 검토 메뉴 권한을 적용한다. */
    private String requireReviewer() {
        String loginId = developerChecker.requireStandardReviewer();
        developerChecker.requireMenu(loginId, "DVP_STD_REVIEW");
        return loginId;
    }

    /** [2 단계] 기존 status 기반 호출에는 기존 응답 목록 형식을 제공한다. */
    public List<StandardResponses.Request> getReviewList(String status) {
        ReviewScope scope = reviewScope();
        String target = StringUtils.defaultIfBlank(status, STATUS_REQUESTED);
        return mapper.selectReviewList(target, scope.reviewerId(), scope.admin()).stream()
                .map(StandardResponses.Request::from).toList();
    }

    /**
     * 메소드명 : review
     * 하는 일  : 업무 담당자가 신청을 승인·보완 요청·반려한다. 승인은 표준 용어·도메인으로 등록하고, 보완 요청은 신청자에게 할 일을 만든다.
     *            request.description 이 있으면 업무 정의를 그 값으로 바꾸고(승인 시 표준에 등록되는 정의), 다른 담당자에게 지정된 신청은 최고관리자만 처리한다.
     * @throws BusinessException DVP_005 신청 없음, DVP_007 처리 불가 상태, DVP_008 의견 없음, DVP_003 승인 시 중복, DVP_012 다른 담당자 지정
     * <pre>[사용처] StandardController.review</pre>
     */
    @Transactional // 상태 전이와 표준 등록·보완 할 일을 함께 반영한다.
    public StandardResponses.Request review(Long reqId, StandardReviewRequest request) {
        String loginId = requireReviewer();
        CamelHashMap current = mapper.lockRequest(reqId);
        if (current == null) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_FOUND);
        }
        if (!STATUS_REQUESTED.equals(current.getString("statusCode"))) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_REVIEWABLE);
        }
        requireAssignedOrAdmin(current, loginId);
        String definition = StringUtils.trimToNull(request.description());
        if (definition != null) {
            current.set("description", definition); // 승인 시 표준 등록에 바뀐 정의를 쓴다
        }
        boolean approve = DECISION_APPROVE.equals(request.decision());
        String comment = StringUtils.trimToNull(request.comment());
        if (!approve && comment == null) {
            throw new BusinessException(DevPortalErrorCode.REVIEW_COMMENT_REQUIRED);
        }
        Long appliedTermId = approve ? registerStandard(current, loginId) : null;
        String status = approve ? STATUS_APPROVED : DECISION_SUPPLEMENT.equals(request.decision()) ? STATUS_SUPPLEMENT : STATUS_REJECTED;
        CamelHashMap values = new CamelHashMap().set("reqId", reqId).set("status", status).set("comment", comment)
                .set("appliedTermId", appliedTermId).set("description", definition).set("loginId", loginId);
        if (mapper.reviewRequest(values) == 0) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_REVIEWABLE);
        }
        if (STATUS_SUPPLEMENT.equals(status)) {
            createSupplementTask(current, loginId);
        }
        return StandardResponses.Request.from(mapper.lockRequest(reqId));
    }

    /**
     * 메소드명 : assign
     * 하는 일  : 신청의 업무 담당자를 지정하거나(assigneeId 있음) 해제한다(null). 담당자는 데이터 표준 담당자·최고관리자만 될 수 있다.
     * @throws BusinessException DVP_005 신청 없음, DVP_007 처리 불가 상태, DVP_012 다른 담당자 지정, DVP_013 담당자 대상 아님
     * <pre>[사용처] StandardController.assign</pre>
     */
    @Transactional
    public StandardResponses.Request assign(Long reqId, Long assigneeId) {
        String loginId = requireReviewer();
        CamelHashMap current = mapper.lockRequest(reqId);
        if (current == null) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_FOUND);
        }
        if (!STATUS_REQUESTED.equals(current.getString("statusCode"))) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_REVIEWABLE);
        }
        requireAssignedOrAdmin(current, loginId);
        if (assigneeId != null) {
            String assigneeLoginId = mapper.selectLoginId(assigneeId);
            if (assigneeLoginId == null || !developerChecker.isStandardReviewer(assigneeLoginId)) {
                throw new BusinessException(DevPortalErrorCode.ASSIGNEE_INVALID);
            }
        }
        mapper.updateAssignee(reqId, assigneeId, loginId);
        return StandardResponses.Request.from(mapper.lockRequest(reqId));
    }

    /** [2 단계] 화면 검색 조건과 담당 범위를 같은 SQL에 넣어 페이징한다. */
    public DevPage<StandardReviewViews.Row> getReviewPage(StandardReviewQuery query) {
        ReviewScope scope = reviewScope();
        LocalDate today = DateTimeUtils.today();
        LocalDate tomorrow = today.plusDays(1);
        return DevPage.from(PageResponse.ofLoaded(
                mapper.countReviewPage(query, scope.reviewerId(), scope.admin(), today, tomorrow), query,
                () -> mapper.selectReviewPage(query, scope.reviewerId(), scope.admin(), today, tomorrow).stream()
                        .map(StandardReviewViews.Row::from).toList()));
    }

    /** [2 단계] 서울 기준 오늘 처리 건을 계산하며 기존 검토 가시 범위를 적용한다. */
    public StandardReviewViews.Summary getReviewSummary() {
        ReviewScope scope = reviewScope();
        LocalDate today = DateTimeUtils.today();
        return StandardReviewViews.Summary.from(mapper.selectReviewSummary(scope.reviewerId(), scope.admin(), today, today.plusDays(1)));
    }

    /** [2 단계] 담당 범위 밖 신청은 상세에서 식별자의 존재가 드러나지 않게 404로 처리한다. */
    public StandardReviewViews.Detail getReviewDetail(Long id) {
        ReviewScope scope = reviewScope();
        CamelHashMap row = mapper.selectReviewDetail(id, scope.reviewerId(), scope.admin());
        if (row == null) {
            throw new BusinessException(DevPortalErrorCode.REQUEST_NOT_FOUND);
        }
        return new StandardReviewViews.Detail(StandardReviewViews.Row.from(row), StandardResponses.Request.from(row));
    }

    private ReviewScope reviewScope() {
        String loginId = requireReviewer();
        return new ReviewScope(userIdResolver.requireUserId(loginId), developerChecker.isAdministrator(loginId));
    }

    private record ReviewScope(Long reviewerId, boolean admin) {
    }

    // ------------------------------------------------------------------------
    // [내부] 검증 · 값 구성 · 표준 등록 · 보완 할 일
    // ------------------------------------------------------------------------

    /** 다른 담당자에게 지정된 신청은 최고관리자만 다룬다. 미지정이거나 내게 지정됐으면 통과. */
    private void requireAssignedOrAdmin(CamelHashMap request, String loginId) {
        Long assigneeId = request.getLong("assigneeId");
        if (assigneeId != null && !assigneeId.equals(userIdResolver.requireUserId(loginId)) && !developerChecker.isAdministrator(loginId)) {
            throw new BusinessException(DevPortalErrorCode.REVIEW_NOT_ASSIGNED);
        }
    }

    /** 신청 검증: 용어는 기존 도메인이 있어야 하고, 같은 이름·컬럼명의 표준 또는 진행 중 신청이 없어야 한다. */
    private void validateRequest(StandardRequestSaveRequest request, long excludeReqId) {
        String eng = StringUtils.defaultString(request.eng());
        if (TYPE_TERM.equals(request.type()) && mapper.countDomainById(request.domainId()) == 0) {
            throw new BusinessException(DevPortalErrorCode.DOMAIN_NOT_FOUND);
        }
        if (mapper.countStandardByName(request.type(), request.name().trim(), eng) > 0
                || mapper.countOpenRequests(request.type(), request.name().trim(), eng, excludeReqId) > 0) {
            throw new BusinessException(DevPortalErrorCode.STANDARD_DUPLICATED);
        }
    }

    /** 신청 입력을 저장 값으로 바꾼다. 유형에 맞지 않는 항목(예: 도메인 신청의 domainId)은 비운다. */
    private CamelHashMap requestValues(StandardRequestSaveRequest request, String loginId) {
        boolean term = TYPE_TERM.equals(request.type());
        return new CamelHashMap()
                .set("reqTypeCode", request.type())
                .set("reqName", request.name().trim())
                .set("reqEng", term ? StringUtils.trimToNull(request.eng()) : null)
                .set("domainId", term ? request.domainId() : null)
                .set("dataType", term ? null : request.dataType())
                .set("dataLength", term ? null : request.dataLength())
                .set("decimalLen", term ? null : request.decimalLen())
                .set("description", request.description().trim())
                .set("loginId", loginId);
    }

    /** 승인: 신청 유형에 맞는 표준(용어 또는 도메인)을 등록하고 용어면 PK 를 돌려준다. 같은 이름이 생겼으면 중복 오류. */
    private Long registerStandard(CamelHashMap request, String loginId) {
        String type = request.getString("reqTypeCode");
        try {
            if (TYPE_TERM.equals(type)) {
                CamelHashMap term = new CamelHashMap().set("termName", request.getString("reqName"))
                        .set("termEng", request.getString("reqEng")).set("domainId", request.getLong("domainId"))
                        .set("description", request.getString("description")).set("loginId", loginId);
                mapper.insertTerm(term);
                return term.getLong("termId");
            }
            CamelHashMap domain = new CamelHashMap().set("domainName", request.getString("reqName"))
                    .set("dataType", request.getString("dataType")).set("dataLength", request.getInteger("dataLength"))
                    .set("decimalLen", request.getInteger("decimalLen")).set("description", request.getString("description"))
                    .set("loginId", loginId);
            mapper.insertDomain(domain);
            return null; // 도메인 승인은 용어 연결이 없다
        } catch (DuplicateKeyException ex) {
            throw new BusinessException(DevPortalErrorCode.STANDARD_DUPLICATED);
        }
    }

    /** 보완 요청 시 신청자에게 보완 기한(7일)이 있는 "표준 신청 보완" 할 일을 만든다. */
    private void createSupplementTask(CamelHashMap request, String loginId) {
        CamelHashMap task = new CamelHashMap()
                .set("assigneeId", request.getLong("requesterId"))
                .set("taskTypeCode", TASK_STD_SUPPLEMENT)
                .set("title", "표준 신청 보완: " + request.getString("reqName"))
                .set("dueDate", DateTimeUtils.today().plusDays(SUPPLEMENT_DUE_DAYS))
                .set("refNote", REF_PREFIX + request.getLong("reqId"))
                .set("loginId", loginId);
        workMapper.insertTask(task);
    }

    /** 내 신청 1건. 없으면 DVP_005. */
    private CamelHashMap findMine(Long userId, Long reqId) {
        return mapper.selectMyRequests(userId, null).stream()
                .filter(row -> reqId.equals(row.getLong("reqId"))).findFirst()
                .orElseThrow(() -> new BusinessException(DevPortalErrorCode.REQUEST_NOT_FOUND));
    }


    /** 건수가 0 이면 조회 없이 빈 페이지, 아니면 목록을 변환해 페이지 응답으로 만든다. */
    private <T> PageResponse<T> page(StandardSearchRequest condition, long total,
            java.util.function.Supplier<List<CamelHashMap>> rows, java.util.function.Function<CamelHashMap, T> converter) {
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        return PageResponse.of(rows.get().stream().map(converter).toList(), total, condition);
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 표준 서비스. 데이터 흐름: 조회 = 권한 → 건수 → 목록 → DTO / 신청 = 검증(중복·도메인) → 저장 / 검토 = 행 잠금 → 상태 전이 → 표준 등록·보완 할 일.
 * - 보안 관련: 서버 인가(개발자·관리자), 본인 신청만 수정(IDOR 방지), 신청자·상태를 서버가 결정(과다 할당 방지) → SonarQube·ZAP 점검 대상.
 * - 표준 신청 검토는 데이터 표준 담당자(STD_STEWARD)와 최고관리자만 한다(DeveloperChecker.requireStandardReviewer). 개발자는 신청만 가능하다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 상태 전이: 신청은 정해진 순서로만 상태가 바뀐다(REQUESTED → 승인·보완·반려 → 재신청). 허용되지 않은 순서는 서버가 거부한다.
 * 2) 행 잠금: 검토 중에 같은 신청이 동시에 바뀌지 않게 FOR UPDATE 로 잠그고, 처리 전 상태일 때만 UPDATE 한다.
 * ============================================================================
 */
