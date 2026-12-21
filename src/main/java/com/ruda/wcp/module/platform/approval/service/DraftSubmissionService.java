package com.ruda.wcp.module.platform.approval.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.owasp.encoder.Encode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.util.DateTimeUtils;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.platform.approval.ApprovalErrorCode;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalSubmitRequest;
import com.ruda.wcp.module.platform.approval.dto.request.PortalDraftRequest;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalResponse;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalSubmitResponse;
import com.ruda.wcp.module.platform.approval.dto.response.PortalDraftResponses;
import com.ruda.wcp.module.platform.approval.mapper.ApprovalMapper;
import com.ruda.wcp.module.platform.approval.model.ApprovalDocument;
import com.ruda.wcp.module.platform.approval.model.PortalBoxQuery;
import com.ruda.wcp.shared.auth.CurrentUserProvider;
import com.ruda.wcp.shared.auth.UserIdResolver;

import lombok.RequiredArgsConstructor;

/** 포털 기안 화면 계약을 기존 결재 엔진의 권한·상태 전이에 연결한다. */
@Service
@RequiredArgsConstructor
public class DraftSubmissionService {
    private final ApprovalService approvalService;
    private final ApprovalMapper approvalMapper;
    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver;

    public PortalDraftResponses.Page list(String box, String scope, LocalDate from, LocalDate to,
            String keyword, String urgent, String sort, int page, int size) {
        if (!Set.of("DRAFT", "MY_ING", "MY_DONE", "MY_RETURNED", "CC").contains(box)
                || (!"MINE".equals(scope) && !"ACTED".equals(scope))
                || ("ACTED".equals(scope) && !"MY_DONE".equals(box))
                || (urgent != null && !Set.of("Y", "N").contains(urgent))
                || (from != null && to != null && (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > 366))) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        String safeSort = "submitted_at,asc".equals(sort) ? "oldest"
                : "title,asc".equals(sort) ? "title" : "newest";
        PortalBoxQuery query = new PortalBoxQuery(currentUserId(), box, scope, from, to,
                keyword == null || keyword.isBlank() ? null : keyword.trim(), urgent,
                size, (long) (page - 1) * size, safeSort);
        long total = approvalMapper.countPortalBoxDocuments(query);
        List<ApprovalResponse> rows = approvalMapper.selectPortalBoxDocuments(query).stream()
                .map(document -> ApprovalResponse.from(document,
                        approvalMapper.selectLines(document.getAprvDocId()))).toList();
        return new PortalDraftResponses.Page(rows, total, page, size,
                (int) ((total + size - 1) / size));
    }

    public PortalDraftResponses.Summary summary() {
        Long userId = currentUserId();
        long ing = countBox(userId, "MY_ING");
        long done = countBox(userId, "MY_DONE");
        long returned = countBox(userId, "MY_RETURNED");
        long cc = countBox(userId, "CC");
        return new PortalDraftResponses.Summary(ing, done, returned, cc, null, DateTimeUtils.now());
    }

    private long countBox(Long userId, String box) {
        return approvalMapper.countPortalBoxDocuments(new PortalBoxQuery(userId, box, "MINE", null, null,
                null, null, 1, 0, "newest"));
    }

    public ApprovalResponse detail(Long id) {
        return approvalService.getDetail(id);
    }

    @Transactional
    public PortalDraftResponses.Save save(PortalDraftRequest request, boolean draft, Long pathId) {
        if (request.force()) throw new BusinessException(CommonErrorCode.CONFLICT);
        if (!draft && (request.title() == null || request.title().isBlank()
                || request.body() == null || request.body().isBlank() || request.formId() == null)) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (pathId != null && request.docId() != null && !pathId.equals(request.docId())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (pathId == null && request.docId() != null) pathId = request.docId();
        if (pathId != null && request.version() == null) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        ApprovalSubmitRequest mapped = mapRequest(request, draft);
        ApprovalSubmitResponse result = pathId == null ? approvalService.submit(mapped)
                : approvalService.updateDraft(pathId, request.version(), mapped);
        return new PortalDraftResponses.Save(result.id(), result.version(), result.status(),
                DateTimeUtils.now(), null);
    }

    public PortalDraftResponses.Deleted delete(Long id, Long version) {
        approvalService.deleteDraft(id, version);
        return new PortalDraftResponses.Deleted(id);
    }

    public PortalDraftResponses.Action withdraw(Long id, Long version) {
        approvalService.withdraw(id, version);
        return new PortalDraftResponses.Action("CANCEL", version + 1);
    }

    @Transactional
    public PortalDraftResponses.Copy copy(Long sourceId, boolean includeLines, boolean includeUrgent,
            boolean includeFiles) {
        ApprovalResponse source = approvalService.getDetail(sourceId);
        if (!currentUserId().equals(source.drafter())) throw new BusinessException(ApprovalErrorCode.DOCUMENT_NOT_FOUND);
        if ("DRAFT".equals(source.status())) throw new BusinessException(ApprovalErrorCode.INVALID_STATE);
        ApprovalSubmitRequest request = new ApprovalSubmitRequest();
        request.setType(source.type());
        request.setTitle(source.title());
        request.setContent(source.content());
        request.setDraft(true);
        request.setUrgent(includeUrgent && source.urgent());
        request.setFormCode(source.formCode());
        request.setFormData(source.formData());
        request.setDraftDeptId(source.draftDeptId());
        if (includeLines) {
            request.setLines(source.line().stream().map(line ->
                    new ApprovalSubmitRequest.Item(line.id(), line.type(), false)).toList());
        }
        ApprovalSubmitResponse result = approvalService.submit(request);
        return new PortalDraftResponses.Copy(result.id(), includeFiles
                ? List.of("첨부파일은 복사되지 않았습니다. 필요한 파일을 다시 등록해 주세요.") : List.of());
    }

    public PortalDraftResponses.Forms forms(String keyword, boolean all) {
        Long userId = currentUserId();
        List<CamelHashMap> rows = approvalMapper.selectPortalForms(userId);
        List<Long> recentIds = approvalMapper.selectRecentFormIds(userId);
        List<PortalDraftResponses.Form> favorites = new ArrayList<>();
        List<PortalDraftResponses.Form> filtered = new ArrayList<>();
        List<PortalDraftResponses.Form> recent = new ArrayList<>();
        for (CamelHashMap row : rows) {
            PortalDraftResponses.Form form = form(row);
            if ("Y".equals(row.getString("favYn"))) favorites.add(form);
            if (recentIds.contains(form.formId())) recent.add(form);
            if (keyword == null || keyword.isBlank() || form.formNm().contains(keyword.trim())) filtered.add(form);
        }
        List<PortalDraftResponses.Form> quick = favorites.isEmpty()
                ? filtered.stream().limit(3).toList() : favorites.stream().limit(3).toList();
        return new PortalDraftResponses.Forms(quick, favorites, recent, all ? filtered : List.of());
    }

    public PortalDraftResponses.Form formDetail(Long formId) {
        currentUserId();
        return form(approvalMapper.selectFormById(formId)
                .orElseThrow(() -> new BusinessException(ApprovalErrorCode.FORM_NOT_FOUND)));
    }

    @Transactional
    public boolean favorite(Long formId, boolean favorite) {
        Long userId = currentUserId();
        if (approvalMapper.lockFavoriteOwner(userId) == null) throw new BusinessException(CommonErrorCode.UNAUTHORIZED);
        formDetail(formId);
        List<CamelHashMap> forms = approvalMapper.selectPortalForms(userId);
        boolean exists = forms.stream().anyMatch(row -> formId.equals(row.getLong("aprvFormId"))
                && "Y".equals(row.getString("favYn")));
        if (favorite && !exists) {
            if (approvalMapper.countFormFavorites(userId) >= 8) throw new BusinessException(CommonErrorCode.CONFLICT);
            approvalMapper.insertFormFavorite(userId, formId);
        } else if (!favorite && exists) {
            approvalMapper.deleteFormFavorite(userId, formId);
        }
        return favorite;
    }

    public PortalDraftResponses.LineSuggestion suggest(Long formId, Long draftDeptId) {
        if (formId != null) formDetail(formId);
        Long userId = currentUserId();
        if (draftDeptId != null && approvalMapper.countUserDepartment(userId, draftDeptId, DateTimeUtils.today()) == 0) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        List<Long> lines = draftDeptId == null ? approvalService.getDefaultLine()
                : approvalMapper.selectDepartmentHeadsForDraft(userId, draftDeptId, DateTimeUtils.today());
        return new PortalDraftResponses.LineSuggestion(lines, List.of(), null,
                lines.isEmpty() ? List.of("자동 결재선을 찾지 못했습니다. 결재자를 직접 선택해 주세요.") : List.of());
    }

    private ApprovalSubmitRequest mapRequest(PortalDraftRequest request, boolean draft) {
        CamelHashMap form = request.formId() == null ? null : approvalMapper.selectFormById(request.formId())
                .orElseThrow(() -> new BusinessException(ApprovalErrorCode.FORM_NOT_FOUND));
        ApprovalSubmitRequest result = new ApprovalSubmitRequest();
        String type = form == null ? "ETC" : form.getString("aprvTypeCode");
        result.setType(type != null && Set.of("AUTH", "WORK", "ETC").contains(type) ? type : "ETC");
        result.setFormCode(form == null ? null : form.getString("formCode"));
        result.setTitle(request.title() == null ? "" : request.title());
        // 포털 요청의 본문은 텍스트로 보관하여 표시 시 스크립트가 실행되지 않게 한다.
        result.setContent(request.body() == null ? "" : Encode.forHtmlContent(request.body()));
        result.setUrgent("Y".equals(request.urgentYn()));
        result.setDraft(draft);
        result.setDraftDeptId(request.draftDeptId());
        result.setFileGrpId(request.fileGrpId());
        result.setFileIds(request.fileIds() == null ? List.of() : request.fileIds());
        result.setFormData(request.formData());
        List<ApprovalSubmitRequest.Item> items = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        if (request.lines() != null) {
            for (PortalDraftRequest.Line line : request.lines()) {
                if (line == null || line.approverId() == null || line.apprTypeCode() == null
                        || !seen.add(line.approverId())) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
                items.add(new ApprovalSubmitRequest.Item(line.approverId(), line.apprTypeCode(), false));
            }
        }
        if (request.cc() != null) {
            for (Long userId : request.cc()) {
                if (userId == null || !seen.add(userId)) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
                items.add(new ApprovalSubmitRequest.Item(userId, "CC", false));
            }
        }
        result.setLines(items);
        return result;
    }

    private static PortalDraftResponses.Form form(CamelHashMap row) {
        return new PortalDraftResponses.Form(row.getLong("aprvFormId"), row.getString("formCode"),
                row.getString("formNm"), row.getString("aprvTypeCode"), row.getString("bizLinkType"),
                row.get("keepYears") == null ? null : row.getInteger("keepYears"),
                row.getString("formTmpl"), row.getString("delegateRole"));
    }

    private Long currentUserId() {
        return userIdResolver.requireUserId(currentUserProvider.getLoginId());
    }
}
