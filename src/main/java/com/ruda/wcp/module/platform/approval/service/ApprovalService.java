package com.ruda.wcp.module.platform.approval.service;

import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.platform.approval.event.ApprovalWithdrawnEvent;
import com.ruda.wcp.module.platform.approval.event.ApprovalSubmitEvent;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalFormResponse;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.global.util.CamelHashMap;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.platform.approval.ApprovalErrorCode;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalDecisionRequest;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalSubmitRequest;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalResponse;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalSubmitResponse;
import com.ruda.wcp.module.platform.approval.dto.response.ApproverResponse;
import com.ruda.wcp.module.platform.approval.dto.response.WaitingApprovalResponse;
import com.ruda.wcp.module.platform.approval.event.ApprovalCompletedEvent;
import com.ruda.wcp.module.platform.approval.mapper.ApprovalMapper;
import com.ruda.wcp.module.platform.approval.mapper.MyLineMapper;
import com.ruda.wcp.module.platform.approval.model.ApprovalDocument;
import com.ruda.wcp.module.platform.approval.model.ApprovalLine;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.platform.approval.service.ApprovalService
 * 프로그램 목적: 순차 전자결재(기안·임시저장, 결재 대기함, 승인·반려, 회수)의 업무 규칙과 상태 전이를 처리한다.
 *  - 업무 설명: 결재선 순서(step_no)대로 한 명씩 결재한다. 현재 순서의 결재자만 승인·반려할 수 있고, 반려하면 즉시 종료된다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 기안·임시저장(submit)  2) 승인·반려(decide)  3) 회수(withdraw)  4) 대기함·내 문서 조회
 * 코딩 순서 : ① 로그인 사용자 → ② 문서·결재선 검증 → ③ 상태 전이(낙관적 잠금 version) → ④ 결과 반환
 *  - 책임      : 결재 상태 전이 규칙 (DRAFT·PROGRESS → APPROVED | REJECTED, 기안자가 회수)
 *  - 허용 의존 : global, module.platform.approval 내부 / 다른 module 참조 금지
 *  - 변경 영향 : /api/platform/approvals, tb_aprv_doc·tb_aprv_line
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.18  WCPS    SANITEC 순차 결재 규칙 이식
 * 2026.11.20  WCPS    상태 코드 상수화·decide 단계 분리·주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Service // 업무 로직 Bean
@Slf4j
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional 로 덮어쓴다
public class ApprovalService {

    /** 결재 문서 상태 (tb_aprv_doc.status_code). */
    private static final String LINE_AGREE = "AGREE"; // 대기함 구분: 합의
    private static final String LINE_APPROVAL = "APPROVAL"; // 대기함 구분: 결재(검토 포함)
    private static final int DELAYED_DAYS = 4; // 기안 후 이 일수가 지나면 지연
    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_PROGRESS = "PROGRESS";
    private static final String STATUS_APPROVED = "APPROVED";
    private static final String STATUS_REJECTED = "REJECTED";
    /** 결재자의 결정 값 (ApprovalDecisionRequest.decision). */
    private static final String DECISION_REJECT = "REJECT";
    /** 결재선 처리 상태 (tb_aprv_line.appr_stat_code). */
    private static final String LINE_READY = "READY";
    private static final String LINE_WAIT = "WAIT";
    /** 결재선 유형 (tb_aprv_line.appr_type_code). */
    private static final String LINE_TYPE_APPR = "APPR";
    private static final String LINE_TYPE_CC = "CC";
    /** 휴가 양식 연동 업무 구분(tb_aprv_form.biz_link_type)과 양식 입력값 JSON 최대 길이. */
    private static final String LINK_LEAVE = "LEAVE";
    private static final int FORM_DATA_MAX_LENGTH = 4000;

    private final ApprovalMapper approvalMapper;
    private final MyLineMapper myLineMapper;
    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)
    private final ApplicationEventPublisher eventPublisher; // 최종 승인·반려를 업무 모듈에 알리는 이벤트 발행(같은 트랜잭션)

    // ------------------------------------------------------------------------
    // [조회] 결재자 후보 · 결재 대기함 · 내 문서
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : getApprovers
     * 하는 일  : 결재선에 지정할 수 있는 사용자 목록 (본인 제외)
     * <pre>[사용처] ApprovalController.getApprovers</pre>
     */
    public List<ApproverResponse> getApprovers() {
        return approvalMapper.selectApprovers(currentUserId()).stream().map(ApproverResponse::from).toList();
    }

    /**
     * 메소드명 : getDefaultLine
     * 하는 일  : 결재선을 비우고 상신할 때 쓰는 기본 결재선(내 부서장). 부서장이 둘 이상이면 임의로 고르지 않고 충돌(409)로 거부한다.
     * <pre>[사용처] ApprovalController.getDefaultLine, submit·updateDraft(결재선 미지정 상신)</pre>
     */
    public List<Long> getDefaultLine() {
        var heads = approvalMapper.selectDefaultDepartmentHeads(currentUserId(), DateTimeUtils.today());
        if (heads.size() > 1) throw new BusinessException(CommonErrorCode.CONFLICT);
        return heads;
    }

    /**
     * 메소드명 : getWaiting
     * 하는 일  : 결재 대기함. 현재 내 순서가 된 진행 중 문서와 결재선을 반환한다.
     * <pre>[사용처] ApprovalController.getWaiting</pre>
     */
    public List<WaitingApprovalResponse> getWaiting() {
        Long userId = currentUserId();
        Map<Long, CamelHashMap> meta = approvalMapper.selectWaitingLineMeta(userId).stream()
                .collect(Collectors.toMap(row -> row.getLong("aprvDocId"), row -> row, (first, second) -> first));
        LocalDate delayedBefore = DateTimeUtils.today().minusDays(DELAYED_DAYS - 1L); // 기안 후 N일째부터 지연
        return approvalMapper.selectWaitingDocuments(userId).stream().map(document -> {
            CamelHashMap line = meta.get(document.getAprvDocId());
            boolean agree = line != null && LINE_AGREE.equals(line.getString("apprTypeCode"));
            boolean proxy = line != null && "Y".equals(line.getString("proxyYn"));
            boolean delayed = !document.getCreatedAt().toLocalDate().isAfter(delayedBefore);
            return new WaitingApprovalResponse(withLines(document), agree ? LINE_AGREE : LINE_APPROVAL, proxy, delayed,
                    proxy ? line.getLong("approverId") : null);
        }).toList();
    }

    /**
     * 메소드명 : getMine
     * 하는 일  : 내가 기안한 문서를 상태·제목 키워드로 조회한다. (빈 문자열은 조건 없음으로 본다)
     * <pre>[사용처] ApprovalController.getMine</pre>
     */
    public List<ApprovalResponse> getMine(String status, String keyword) {
        return approvalMapper.selectMyDocuments(currentUserId(), StringUtils.trimToNull(status), StringUtils.trimToNull(keyword))
                .stream().map(this::withLines).toList();
    }

    // ------------------------------------------------------------------------
    // [변경] 기안 · 승인/반려 · 회수
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : submit
     * 하는 일  : 결재 문서를 등록한다. 임시저장이면 DRAFT, 상신이면 PROGRESS 로 시작하고 결재선을 순서대로 저장한다.
     * @throws BusinessException 결재선 오류(400), 결재자 없음(APR_002)
     * <pre>[사용처] ApprovalController.submit</pre>
     */
    @Transactional
    public ApprovalSubmitResponse submit(ApprovalSubmitRequest request) {
        String loginId = currentUserProvider.getLoginId();
        Long drafterId = userIdResolver.requireUserId(loginId);
        fillDefaultLineIfSubmitting(request);
        Draft draft = prepare(request, drafterId);
        ApprovalDocument document = buildDocument(request, draft, drafterId);
        document.setVersion(0L);
        document.markCreatedBy(loginId);
        approvalMapper.insertDocument(document);
        saveLines(document.getAprvDocId(), draft.specs(), loginId, request.isDraft());
        if (!request.isDraft()) {
            markLineUsed(drafterId, request.getMyLineId());
            publishSubmitted(document);
        }
        log.info("[결재] {} 완료: aprvDocId={}, status={}", request.isDraft() ? "임시저장" : "상신", document.getAprvDocId(), document.getStatusCode());
        return new ApprovalSubmitResponse(document.getAprvDocId(), document.getStatusCode(), document.getVersion());
    }

    /**
     * 메소드명 : updateDraft
     * 하는 일  : 임시저장 문서를 다시 저장하거나(draft=true) 상신으로 전환한다(draft=false). 자동 저장이 같은 문서를 계속 갱신하도록 id 는 유지된다.
     *            version 이 다르면 거부하고, 이미 상신된 문서는 다시 상신할 수 없다(중복 상신 방지).
     * @throws BusinessException 문서 없음·남의 문서(APR_001), 임시저장 아님(APR_003), 동시 수정(APR_006)
     * <pre>[사용처] ApprovalController.updateDraft</pre>
     */
    @Transactional
    public ApprovalSubmitResponse updateDraft(Long aprvDocId, Long version, ApprovalSubmitRequest request) {
        String loginId = currentUserProvider.getLoginId();
        Long drafterId = userIdResolver.requireUserId(loginId);
        requireEditableDraft(findDocument(aprvDocId), drafterId, version);
        fillDefaultLineIfSubmitting(request);
        Draft draft = prepare(request, drafterId);
        ApprovalDocument document = buildDocument(request, draft, drafterId);
        document.setAprvDocId(aprvDocId);
        document.setVersion(version);
        document.markUpdatedBy(loginId);
        if (approvalMapper.updateDraftDocument(document) == 0) {
            throw new BusinessException(ApprovalErrorCode.CONCURRENT_MODIFICATION); // 다른 탭·자동 저장이 먼저 바꿈
        }
        approvalMapper.deleteLines(aprvDocId);
        saveLines(aprvDocId, draft.specs(), loginId, request.isDraft());
        if (!request.isDraft()) {
            markLineUsed(drafterId, request.getMyLineId());
            publishSubmitted(document);
        }
        log.info("[결재] 임시저장 {} 완료: aprvDocId={}", request.isDraft() ? "수정" : "상신 전환", aprvDocId);
        return new ApprovalSubmitResponse(aprvDocId, document.getStatusCode(), version + 1);
    }

    /** 포털 임시저장함에서 본인 문서만 버전 확인 후 삭제한다. 상신 문서는 삭제할 수 없다. */
    // 임시저장은 세지 않는다. 소유 조건은 SQL 에 있다
    private void markLineUsed(Long drafterId, Long myLineId) {
        if (myLineId != null) myLineMapper.markUsed(drafterId, myLineId);
    }

    @Transactional
    public void deleteDraft(Long aprvDocId, Long version) {
        Long drafterId = currentUserId();
        requireEditableDraft(findDocument(aprvDocId), drafterId, version);
        if (approvalMapper.deleteDraftDocument(aprvDocId, drafterId, version) != 1) {
            throw new BusinessException(ApprovalErrorCode.CONCURRENT_MODIFICATION);
        }
    }

    /**
     * 메소드명 : getForms
     * 하는 일  : 사용 중인 결재 양식 목록(전결 가능 직책·보존 년한·연동 업무 포함).
     * <pre>[사용처] ApprovalController.getForms</pre>
     */
    public List<ApprovalFormResponse> getForms() {
        return approvalMapper.selectForms().stream().map(ApprovalFormResponse::from).toList();
    }

    /**
     * 메소드명 : getDetail
     * 하는 일  : 결재 문서 1건과 결재선. 기안자와 결재선(참조 포함)에 든 사람만 볼 수 있고, 임시저장은 기안자만 본다(없으면 404).
     * <pre>[사용처] ApprovalController.getDetail</pre>
     */
    public ApprovalResponse getDetail(Long aprvDocId) {
        Long userId = currentUserId();
        ApprovalDocument document = findDocument(aprvDocId);
        List<ApprovalLine> lines = approvalMapper.selectLines(aprvDocId);
        boolean drafter = userId.equals(document.getDrafterId());
        boolean member = !STATUS_DRAFT.equals(document.getStatusCode()) && lines.stream().anyMatch(line -> userId.equals(line.getApproverId()));
        boolean deputy = STATUS_PROGRESS.equals(document.getStatusCode())
                && approvalMapper.selectCurrentLine(aprvDocId).map(line -> canActFor(line, userId)).orElse(false);
        if (!drafter && !member && !deputy) {
            throw new BusinessException(ApprovalErrorCode.DOCUMENT_NOT_FOUND);
        }
        return ApprovalResponse.from(document, lines);
    }

    /**
     * 메소드명 : decide
     * 하는 일  : 현재 순서의 결재자가 승인·반려한다. 반려는 즉시 REJECTED, 승인은 다음 결재자가 있으면 PROGRESS 유지, 없으면 APPROVED.
     * @throws BusinessException 상태 불일치(APR_003), 동시 수정(APR_006), 반려 사유 없음(APR_005), 현재 결재자 아님(APR_004)
     * <pre>[사용처] ApprovalController.decide</pre>
     */
    @Transactional
    public ApprovalSubmitResponse decide(Long aprvDocId, ApprovalDecisionRequest request) {
        String loginId = currentUserProvider.getLoginId();
        Long approverId = userIdResolver.requireUserId(loginId);

        // [1 단계] 문서가 결재 중이고, 화면이 본 버전과 같은지(낙관적 잠금) 확인
        ApprovalDocument document = findDocument(aprvDocId);
        requireInProgress(document, request.version());

        // [2 단계] 반려 사유와 현재 결재 순서 본인 여부 확인
        String comment = request.comment() == null ? "" : request.comment().trim();
        boolean reject = DECISION_REJECT.equals(request.decision());
        if (reject && comment.isBlank()) {
            throw new BusinessException(ApprovalErrorCode.REJECT_COMMENT_REQUIRED);
        }
        ApprovalLine current = requireCurrentApprover(aprvDocId, approverId);

        // [3 단계] 결재선 결정 기록 → 문서 상태 전이
        recordLineDecision(current, approverId, request.decision(), comment);
        if (!reject && YesNo.Y.equals(current.getDelegateYn())) {
            approvalMapper.skipRemainingLines(aprvDocId); // 전결: 남은 결재 단계를 생략하고 바로 완료
        }
        String nextStatus = nextStatus(aprvDocId, reject);
        if (approvalMapper.updateDocumentStatus(aprvDocId, nextStatus, request.version(), loginId) == 0) {
            throw new BusinessException(ApprovalErrorCode.CONCURRENT_MODIFICATION);
        }
        notifyIfFinished(aprvDocId, document, nextStatus, comment);
        log.info("[결재] 결재 처리 완료: aprvDocId={}, decision={}, nextStatus={}", aprvDocId, request.decision(), nextStatus);
        return new ApprovalSubmitResponse(aprvDocId, nextStatus, request.version() + 1);
    }

    /** 결재자 본인 또는 대결자의 결정을 결재선에 기록한다. 영향 행이 0 이면 다른 사용자가 먼저 처리한 것. */
    private void recordLineDecision(ApprovalLine current, Long approverId, String decision, String comment) {
        int changed = approverId.equals(current.getApproverId())
                ? approvalMapper.updateLineDecision(current.getAprvLineId(), approverId, decision, comment)
                : approvalMapper.updateDeputyDecision(current.getAprvLineId(), current.getApproverId(), approverId, decision, comment);
        if (changed == 0) {
            throw new BusinessException(ApprovalErrorCode.CONCURRENT_MODIFICATION);
        }
    }

    /** 최종 상태(승인·반려)가 되면 원천 업무(휴가 등)가 자기 상태를 맞추도록 이벤트를 보낸다. 진행 중이면 보내지 않는다. */
    private void notifyIfFinished(Long aprvDocId, ApprovalDocument document, String nextStatus, String comment) {
        if (!isFinalStatus(nextStatus)) {
            return;
        }
        eventPublisher.publishEvent(new ApprovalCompletedEvent(aprvDocId, document.getResourceType(),
                document.getResourceId(), STATUS_APPROVED.equals(nextStatus), comment));
    }

    /**
     * 메소드명 : withdraw
     * 하는 일  : 기안자가 결재가 시작되기 전의 문서를 회수한다.
     * @throws BusinessException 동시 수정(APR_006), 회수 불가(APR_007)
     * <pre>[사용처] ApprovalController.withdraw</pre>
     */
    @Transactional
    public void withdraw(Long aprvDocId, Long version) {
        String loginId = currentUserProvider.getLoginId();
        Long drafterId = userIdResolver.requireUserId(loginId);
        ApprovalDocument document = findDocument(aprvDocId);
        if (!document.getVersion().equals(version)) {
            throw new BusinessException(ApprovalErrorCode.CONCURRENT_MODIFICATION);
        }
        if (approvalMapper.withdrawDocument(aprvDocId, drafterId, version, loginId) == 0) {
            throw new BusinessException(ApprovalErrorCode.WITHDRAW_NOT_ALLOWED);
        }
        log.info("[결재] 회수 완료: aprvDocId={}", aprvDocId);
        eventPublisher.publishEvent(new ApprovalWithdrawnEvent(aprvDocId, document.getResourceType(), document.getResourceId()));
    }

    // ------------------------------------------------------------------------
    // [내부] 검증 · 상태 계산 · 조회 보조
    // ------------------------------------------------------------------------

    /** 임시저장 수정 가능 조건: 기안자 본인(남의 문서는 존재 여부를 알리지 않는다) → 임시저장 상태 → 화면이 본 버전과 같음. */
    private static void requireEditableDraft(ApprovalDocument document, Long drafterId, Long version) {
        if (!drafterId.equals(document.getDrafterId())) {
            throw new BusinessException(ApprovalErrorCode.DOCUMENT_NOT_FOUND);
        }
        if (!STATUS_DRAFT.equals(document.getStatusCode())) {
            throw new BusinessException(ApprovalErrorCode.INVALID_STATE);
        }
        if (!document.getVersion().equals(version)) {
            throw new BusinessException(ApprovalErrorCode.CONCURRENT_MODIFICATION);
        }
    }

    /** 결재 처리 가능 조건: 문서가 결재 중(PROGRESS)이고 화면이 본 버전과 같아야 한다. */
    private static void requireInProgress(ApprovalDocument document, Long version) {
        if (!STATUS_PROGRESS.equals(document.getStatusCode())) {
            throw new BusinessException(ApprovalErrorCode.INVALID_STATE);
        }
        if (!document.getVersion().equals(version)) {
            throw new BusinessException(ApprovalErrorCode.CONCURRENT_MODIFICATION);
        }
    }

    /** 현재 결재선의 원결재자와 유효한 대결자의 처리 권한을 판정한다. */
    private ApprovalLine requireCurrentApprover(Long aprvDocId, Long approverId) {
        ApprovalLine current = approvalMapper.selectCurrentLine(aprvDocId)
                .orElseThrow(() -> new BusinessException(ApprovalErrorCode.INVALID_STATE));
        if (!approverId.equals(current.getApproverId()) && !canActFor(current, approverId)) {
            throw new BusinessException(ApprovalErrorCode.NOT_CURRENT_APPROVER);
        }
        return current;
    }

    private boolean canActFor(ApprovalLine line, Long actorId) {
        return approvalMapper.isActiveDeputy(line.getAprvDocId(), line.getApproverId(), actorId);
    }

    /** 승인·반려로 끝난 최종 상태인지(원천 업무에 알려야 하는 상태). */
    private static boolean isFinalStatus(String status) {
        return STATUS_APPROVED.equals(status) || STATUS_REJECTED.equals(status);
    }

    /** 상신(임시저장 아님)인데 결재선이 비었으면 내 부서장을 기본 결재선으로 채운다. */
    private void fillDefaultLineIfSubmitting(ApprovalSubmitRequest request) {
        if (!request.isDraft() && noLines(request)) {
            request.setLine(getDefaultLine());
        }
    }

    /** 결정 직후의 문서 상태. 반려=REJECTED, 승인 후 다음 결재자가 남았으면 PROGRESS, 마지막이면 APPROVED. */
    private String nextStatus(Long aprvDocId, boolean reject) {
        if (reject) {
            return STATUS_REJECTED;
        }
        var next = approvalMapper.selectCurrentLine(aprvDocId);
        next.ifPresent(line -> approvalMapper.updateLineStatus(line.getAprvLineId(), LINE_WAIT)); // 다음 결재자 예정 → 대기
        return next.isPresent() ? STATUS_PROGRESS : STATUS_APPROVED;
    }

    /** 결재선 입력 1행(사용자·유형·전결 허용). */
    private record LineSpec(Long userId, String type, boolean delegate) {
    }

    /** 검증을 마친 입력: 양식 정보, 결재선(참조는 뒤), 양식 입력값 JSON. */
    private record Draft(CamelHashMap form, List<LineSpec> specs, String formDataJson) {
    }

    private static boolean noLines(ApprovalSubmitRequest request) {
        return (request.getLines() == null || request.getLines().isEmpty()) && (request.getLine() == null || request.getLine().isEmpty());
    }

    /** 요청을 검증하고 정리한다: 양식 존재, 결재선 구성(참조 뒤로), 전결 가능 여부, 양식 입력값 크기. */
    private Draft prepare(ApprovalSubmitRequest request, Long drafterId) {
        if (request.getTitle() == null || request.getContent() == null
                || (!request.isDraft() && (request.getTitle().isBlank() || request.getContent().isBlank()))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (request.getDraftDeptId() != null && approvalMapper.countUserDepartment(
                drafterId, request.getDraftDeptId(), DateTimeUtils.today()) == 0) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        validateFiles(request);
        CamelHashMap form = null;
        if (StringUtils.isNotBlank(request.getFormCode())) {
            form = approvalMapper.selectForm(request.getFormCode().trim())
                    .orElseThrow(() -> new BusinessException(ApprovalErrorCode.FORM_NOT_FOUND));
        }
        List<LineSpec> specs = toSpecs(request);
        validateLine(specs, drafterId, request.isDraft(), form);
        String formDataJson = request.getFormData() == null || request.getFormData().isEmpty() ? null : JsonUtils.toJson(request.getFormData());
        if (formDataJson != null && formDataJson.length() > FORM_DATA_MAX_LENGTH) {
            throw new BusinessException(ApprovalErrorCode.FORM_DATA_INVALID);
        }
        if (!request.isDraft() && form != null && LINK_LEAVE.equals(form.getString("bizLinkType"))
                && (request.getFormData() == null || request.getFormData().get("startDate") == null || request.getFormData().get("endDate") == null)) {
            throw new BusinessException(ApprovalErrorCode.FORM_DATA_INVALID); // 휴가 양식은 기간이 있어야 원천 업무를 만들 수 있다
        }
        return new Draft(form, specs, formDataJson);
    }

    private void validateFiles(ApprovalSubmitRequest request) {
        List<Long> ids = request.getFileIds() == null ? List.of() : request.getFileIds();
        if (request.getFileGrpId() == null) {
            if (!ids.isEmpty()) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
            return;
        }
        String loginId = currentUserProvider.getLoginId();
        if (approvalMapper.countOwnedFileGroup(request.getFileGrpId(), loginId) != 1) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        if (ids.stream().anyMatch(id -> id == null || id <= 0) || new HashSet<>(ids).size() != ids.size()
                || (!ids.isEmpty() && approvalMapper.countGroupFiles(request.getFileGrpId(), ids, !request.isDraft()) != ids.size())
                || (!request.isDraft() && approvalMapper.countUnsafeGroupFiles(request.getFileGrpId()) > 0)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    /** lines(유형 포함)를 우선하고, 없으면 line(ID 목록)을 모두 결재(APPR)로 본다. 참조(CC)는 항상 뒤로 보낸다. */
    private static List<LineSpec> toSpecs(ApprovalSubmitRequest request) {
        List<LineSpec> all = new ArrayList<>();
        if (request.getLines() != null && !request.getLines().isEmpty()) {
            request.getLines().forEach(item -> all.add(new LineSpec(item.userId(), item.type(), item.delegate())));
        } else if (request.getLine() != null) {
            request.getLine().forEach(userId -> all.add(new LineSpec(userId, LINE_TYPE_APPR, false)));
        }
        List<LineSpec> ordered = new ArrayList<>(all.stream().filter(spec -> !LINE_TYPE_CC.equals(spec.type())).toList());
        ordered.addAll(all.stream().filter(spec -> LINE_TYPE_CC.equals(spec.type())).toList());
        return ordered;
    }

    /** 요청과 정리된 입력을 문서 모델로 옮긴다. 진행 순번은 상신이면 1, 임시저장이면 0. */
    private ApprovalDocument buildDocument(ApprovalSubmitRequest request, Draft draft, Long drafterId) {
        ApprovalDocument document = new ApprovalDocument();
        document.setAprvTypeCode(request.getType());
        String linkType = draft.form() == null ? null : draft.form().getString("bizLinkType");
        boolean leaveForm = LINK_LEAVE.equals(linkType);
        document.setResourceType(leaveForm ? LINK_LEAVE : StringUtils.trimToNull(request.getResourceType()));
        document.setResourceId(leaveForm ? null : StringUtils.trimToNull(request.getResourceId())); // 휴가 신청 ID 는 서버가 만든다(요청값 불신)
        document.setTitle(request.getTitle().trim());
        document.setContent(request.getContent().trim());
        document.setUrgentYn(request.isUrgent() ? YesNo.Y : YesNo.N);
        document.setStatusCode(request.isDraft() ? STATUS_DRAFT : STATUS_PROGRESS);
        document.setDrafterId(drafterId);
        document.setFormCode(request.getFormCode() == null ? null : request.getFormCode().trim());
        document.setFormDataJson(draft.formDataJson());
        document.setDraftDeptId(request.getDraftDeptId());
        document.setFileGrpId(request.getFileGrpId());
        document.setTotStepCnt((int) draft.specs().stream().filter(spec -> !LINE_TYPE_CC.equals(spec.type())).count());
        document.setCurrStepNo(request.isDraft() || document.getTotStepCnt() == 0 ? 0 : 1);
        return document;
    }

    /** 상신 직후 원천 업무(예: 휴가 신청)를 같은 트랜잭션에서 만들게 알린다. 실패하면 상신도 롤백되고, 성공하면 원천 업무 ID 를 문서에 연결한다. */
    private void publishSubmitted(ApprovalDocument document) {
        if (document.getResourceType() == null) {
            return;
        }
        Map<String, Object> data = document.getFormDataJson() == null ? Map.of() : JsonUtils.toMap(document.getFormDataJson());
        ApprovalSubmitEvent event = ApprovalSubmitEvent.of(document.getAprvDocId(), document.getResourceType(), data);
        eventPublisher.publishEvent(event);
        if (event.link().resourceId() != null) {
            approvalMapper.updateResourceId(document.getAprvDocId(), event.link().resourceId());
        }
    }

    /** 결재선을 순서대로 step_no 1, 2, 3 ... 으로 저장한다. 상신이면 첫 결재 단계(참조 제외)만 대기, 나머지는 예정. */
    private void saveLines(Long aprvDocId, List<LineSpec> specs, String loginId, boolean draft) {
        int step = 1;
        boolean waitAssigned = false;
        for (LineSpec spec : specs) {
            ApprovalLine line = new ApprovalLine();
            line.setAprvDocId(aprvDocId);
            line.setApproverId(spec.userId());
            line.setApprTypeCode(spec.type());
            line.setDelegateYn(spec.delegate() ? YesNo.Y : YesNo.N);
            boolean wait = !draft && !waitAssigned && !LINE_TYPE_CC.equals(spec.type());
            waitAssigned |= wait;
            line.setApprStatCode(wait ? LINE_WAIT : LINE_READY);
            line.setStepNo(step++);
            line.setCreatedBy(loginId);
            approvalMapper.insertLine(line);
        }
    }

    /**
     * 결재선 검증: 상신이면 결재 단계(참조 제외) 1명 이상, 중복·null·기안자 본인 금지, 모두 사용 중인 사용자여야 한다.
     * 전결 허용은 결재(APPR) 유형이고 양식의 전결 가능 직책과 결재자 직책이 같을 때만 허용한다(화면 값을 믿지 않고 서버가 판단).
     */
    private void validateLine(List<LineSpec> specs, Long drafterId, boolean draft, CamelHashMap form) {
        long actionCount = specs.stream().filter(spec -> !LINE_TYPE_CC.equals(spec.type())).count();
        if (actionCount > 10 || specs.size() - actionCount > 30) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        boolean hasApprover = specs.stream().anyMatch(spec -> !LINE_TYPE_CC.equals(spec.type()));
        if (!draft && !hasApprover) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        List<Long> ids = specs.stream().map(LineSpec::userId).toList();
        Set<Long> unique = new HashSet<>(ids);
        if (unique.size() != ids.size() || unique.contains(null) || unique.contains(drafterId)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (!ids.isEmpty() && approvalMapper.countActiveUsers(ids) != ids.size()) {
            throw new BusinessException(ApprovalErrorCode.APPROVER_NOT_FOUND);
        }
        for (LineSpec spec : specs) {
            if (spec.delegate() && !delegateAllowed(spec, form)) {
                throw new BusinessException(ApprovalErrorCode.DELEGATE_NOT_ALLOWED);
            }
        }
    }

    private boolean delegateAllowed(LineSpec spec, CamelHashMap form) {
        String role = form == null ? null : form.getString("delegateRole");
        return LINE_TYPE_APPR.equals(spec.type()) && StringUtils.isNotBlank(role)
                && approvalMapper.selectDutyCode(spec.userId()).filter(role::equals).isPresent();
    }

    /** 문서에 결재선을 붙여 응답으로 변환 (문서마다 결재선을 조회한다). */
    private ApprovalResponse withLines(ApprovalDocument document) {
        return ApprovalResponse.from(document, approvalMapper.selectLines(document.getAprvDocId()));
    }

    /**
     * 메소드명 : findDocument
     * 하는 일  : 결재 문서 1건을 조회하고 없으면 예외를 던진다.
     * @param id 문서 PK
     * @return 결재 문서
     * @throws BusinessException DOCUMENT_NOT_FOUND
     * <pre>
     *  [사용처] 결재 상신·승인·반려
     * </pre>
     */
    private ApprovalDocument findDocument(Long id) {
        return approvalMapper.selectDocument(id)
                .orElseThrow(() -> new BusinessException(ApprovalErrorCode.DOCUMENT_NOT_FOUND));
    }

    /**
     * 메소드명 : currentUserId
     * 하는 일  : 로그인한 사용자의 PK 를 돌려준다. Service 에서 HTTP·Security 객체를 직접 쓰지 않도록 CurrentUserProvider 를 거친다.
     * @return 사용자 PK
     * <pre>
     *  [사용처] 결재 메서드
     * </pre>
     */
    private Long currentUserId() {
        return userIdResolver.requireUserId(currentUserProvider.getLoginId());
    }

}

/* ============================================================================
 * [코드 리뷰] 순차 결재 서비스. 데이터 흐름: Controller → 로그인 사용자 → 문서·결재선 검증 → 상태 전이(version 낙관적 잠금) → 응답.
 * - 보안 관련: 현재 결재자 본인 검증·기안자 본인 회수(IDOR 방지), 낙관적 잠금(동시 처리 방지) → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 상태·결정 값은 enum 으로 올리고 DB 코드와 매핑하면 오타를 컴파일 시점에 잡을 수 있다. 목록은 문서마다 결재선을 조회한다(N+1).
 *
 * [초보자 핵심 개념 2가지]
 * 1) 낙관적 잠금: 문서에 version 을 두고 "내가 본 버전일 때만" UPDATE 한다. 다른 사람이 먼저 바꿨으면 영향 행이 0 이라 실패한다.
 * 2) 상태 전이: 문서는 정해진 순서로만 상태가 바뀐다(DRAFT·PROGRESS → APPROVED 또는 REJECTED). 허용 전이를 코드로 고정해 잘못된 처리를 막는다.
 * ============================================================================
 */
