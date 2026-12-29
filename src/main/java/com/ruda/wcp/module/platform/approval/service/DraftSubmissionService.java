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
import com.ruda.wcp.global.excel.ExcelUtils;
import com.ruda.wcp.global.excel.ExcelUtils.ExcelColumn;
import com.ruda.wcp.global.api.ExportFile;
import com.ruda.wcp.module.platform.approval.ApprovalErrorCode;
import com.ruda.wcp.module.platform.approval.dto.request.ApprovalSubmitRequest;
import com.ruda.wcp.module.platform.approval.dto.request.PortalDraftRequest;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalResponse;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalSubmitResponse;
import com.ruda.wcp.module.platform.approval.dto.response.PortalDraftResponses;
import com.ruda.wcp.module.platform.approval.mapper.ApprovalMapper;
import com.ruda.wcp.module.platform.approval.model.ApprovalDocument;
import com.ruda.wcp.module.platform.approval.model.PortalBoxQuery;
import com.ruda.wcp.global.security.CurrentUserProvider;
import com.ruda.wcp.global.security.UserIdResolver;
import com.ruda.wcp.global.audit.AccessAction;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;

/**
 * 포털 기안 화면 계약을 기존 결재 엔진의 권한·상태 전이에 연결한다.
 * [변경 2026.12.29] 내보내기·목록·요청 변환을 작은 메서드로 분리 — 동작 변경 없음
 */
@Service
@RequiredArgsConstructor
public class DraftSubmissionService {
    private final ApprovalService approvalService;
    private final ApprovalMapper approvalMapper;
    private final CurrentUserProvider currentUserProvider;
    private final UserIdResolver userIdResolver;
    private final LogRecorder logRecorder;

    @Transactional(readOnly = true)
    public boolean canExportMyDocuments() {
        return approvalMapper.countApprovalExportPermission(currentUserId()) > 0;
    }

    /** 현재 화면의 문서 ID를 다시 검증해 본인 기안 문서만 내보낸다. */
    @Transactional
    public ExportFile exportMyDocuments(String box, List<Long> ids, String sort, String clientIp) {
        requireValidExportRequest(box, ids);
        Long userId = currentUserId();
        if (approvalMapper.countApprovalExportPermission(userId) == 0) {
            throw new BusinessException(CommonErrorCode.FORBIDDEN);
        }
        List<CamelHashMap> rows = approvalMapper.selectMyExportDocuments(userId, box, ids,
                "oldest".equals(sort) ? "oldest" : "newest");
        // 요청한 ID 중 하나라도 본인 문서가 아니면 건수가 줄어든다 → 전체를 거부한다
        if (rows.size() != ids.size()) throw new BusinessException(CommonErrorCode.FORBIDDEN);
        logRecorder.recordPersonalDataAccess(currentUserProvider.getLoginId(), "APPROVAL",
                LogRecorder.TARGET_LIST, AccessAction.EXPORT.code(),
                "결재 현황 엑셀 " + box + " " + rows.size() + "건", clientIp);
        return ExcelUtils.toTimestampedExportFile("my-approvals-", "내 기안 문서", exportColumns(), rows);
    }

    /** 내보낼 수 있는 문서함인지, ID 목록이 비어 있지 않고 중복이 없으며 1,000건 이하인지 확인한다. */
    private static void requireValidExportRequest(String box, List<Long> ids) {
        boolean badBox = !Set.of("MY_ING", "MY_DONE", "MY_RETURNED").contains(box);
        boolean badIds = ids == null || ids.isEmpty() || ids.stream().anyMatch(id -> id == null || id <= 0)
                || ids.size() != new HashSet<>(ids).size();
        if (badBox || badIds) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (ids.size() > 1000) throw new BusinessException(ApprovalErrorCode.EXPORT_LIMIT_EXCEEDED);
    }

    private static List<ExcelColumn<CamelHashMap>> exportColumns() {
        return List.of(
                new ExcelColumn<>("문서번호", row -> row.getString("docNo") == null
                        ? "문서 ID " + row.getLong("aprvDocId") : row.getString("docNo")),
                new ExcelColumn<>("양식", row -> row.getString("formNm")),
                new ExcelColumn<>("제목", row -> row.getString("title")),
                new ExcelColumn<>("상태", row -> statusName(row.getString("statusCode"))),
                new ExcelColumn<>("상신일", row -> row.get("submittedAt")),
                new ExcelColumn<>("완료일", row -> row.get("completedAt")),
                new ExcelColumn<>("현재 결재자", row -> row.getString("currentApprover")));
    }

    private static String statusName(String statusCode) {
        return switch (statusCode) {
            case "DRAFT" -> "임시저장";
            case "PROGRESS" -> "진행 중";
            case "APPROVED" -> "완료";
            case "REJECTED" -> "반려";
            case "WITHDRAWN", "CANCEL" -> "회수";
            default -> statusCode;
        };
    }

    public PortalDraftResponses.Page list(String box, String scope, LocalDate from, LocalDate to,
            String keyword, String urgent, String sort, int page, int size) {
        requireValidBoxRequest(box, scope, from, to, urgent);
        // 화면의 정렬 값은 고정된 3가지 키로만 바꿔 SQL 에 전달한다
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

    /** ACTED(내가 처리한 문서) 범위는 완료함에서만 쓰고, 기간은 366일 이내여야 한다. */
    private static void requireValidBoxRequest(String box, String scope, LocalDate from, LocalDate to, String urgent) {
        boolean badBox = !Set.of("DRAFT", "WAIT", "MY_ING", "MY_DONE", "MY_RETURNED", "CC").contains(box);
        boolean badScope = (!"MINE".equals(scope) && !"ACTED".equals(scope))
                || ("ACTED".equals(scope) && !"MY_DONE".equals(box));
        boolean badUrgent = urgent != null && !Set.of("Y", "N").contains(urgent);
        boolean badPeriod = from != null && to != null && (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > 366);
        if (badBox || badScope || badUrgent || badPeriod) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
    }

    public PortalDraftResponses.Summary summary() {
        Long userId = currentUserId();
        long ing = countBox(userId, "MY_ING");
        long done = countBox(userId, "MY_DONE");
        long returned = countBox(userId, "MY_RETURNED");
        long cc = countBox(userId, "CC");
        return new PortalDraftResponses.Summary(ing, done, returned, cc, null, DateTimeUtils.now());
    }

    /** 결재 현황 탭: 완료만 기본 최근 1개월의 완료일로 제한한다. */
    @Transactional(readOnly = true)
    public PortalDraftResponses.Summary doneTabsSummary() {
        Long userId = currentUserId();
        LocalDate today = DateTimeUtils.today();
        long done = approvalMapper.countRecentMyDone(userId,
                today.minusMonths(1).plusDays(1).atStartOfDay(), today.plusDays(1).atStartOfDay());
        return new PortalDraftResponses.Summary(countBox(userId, "MY_ING"), done,
                countBox(userId, "MY_RETURNED"), countBox(userId, "CC"), null, DateTimeUtils.now());
    }

    /** 대기함 목록과 같은 현재 결재 차례 조건으로 전체·긴급 건수를 집계한다. */
    @Transactional(readOnly = true)
    public PortalDraftResponses.WaitSummary waitSummary() {
        Long userId = currentUserId();
        long total = approvalMapper.countPortalBoxDocuments(new PortalBoxQuery(userId, "WAIT", "MINE",
                null, null, null, null, 1, 0, "newest"));
        long urgent = approvalMapper.countPortalBoxDocuments(new PortalBoxQuery(userId, "WAIT", "MINE",
                null, null, null, "Y", 1, 0, "newest"));
        return new PortalDraftResponses.WaitSummary(total, urgent, "TOTAL_URGENT_ONLY");
    }

    private long countBox(Long userId, String box) {
        return approvalMapper.countPortalBoxDocuments(new PortalBoxQuery(userId, box, "MINE", null, null,
                null, null, 1, 0, "newest"));
    }

    public ApprovalResponse detail(Long id) {
        return approvalService.getDetail(id);
    }

    /** 포털 결재도 플랫폼 결재와 동일한 현재 순서 및 대결 권한 판정을 거친다. */
    public PortalDraftResponses.Action decide(Long id, String decision, String comment, Long version) {
        var result = approvalService.decide(id,
                new com.ruda.wcp.module.platform.approval.dto.request.ApprovalDecisionRequest(decision, comment, version));
        return new PortalDraftResponses.Action(result.status(), result.version());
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
    public int favorite(Long formId, boolean favorite) {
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
        return approvalMapper.countFormFavorites(userId);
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

    /** 포털 화면의 요청을 결재 엔진이 받는 요청으로 바꾼다. */
    private ApprovalSubmitRequest mapRequest(PortalDraftRequest request, boolean draft) {
        CamelHashMap form = request.formId() == null ? null : approvalMapper.selectFormById(request.formId())
                .orElseThrow(() -> new BusinessException(ApprovalErrorCode.FORM_NOT_FOUND));
        ApprovalSubmitRequest result = new ApprovalSubmitRequest();
        result.setType(approvalType(form));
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
        result.setLines(toLines(request.lines(), request.cc()));
        return result;
    }

    /** 양식이 없거나 알 수 없는 유형이면 기타(ETC)로 처리한다. */
    private static String approvalType(CamelHashMap form) {
        String type = form == null ? "ETC" : form.getString("aprvTypeCode");
        return type != null && Set.of("AUTH", "WORK", "ETC").contains(type) ? type : "ETC";
    }

    /** 결재선 뒤에 참조자를 붙인다. 한 사람은 결재선·참조를 통틀어 한 번만 지정할 수 있다. */
    private static List<ApprovalSubmitRequest.Item> toLines(List<PortalDraftRequest.Line> lines, List<Long> cc) {
        List<ApprovalSubmitRequest.Item> items = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        if (lines != null) {
            for (PortalDraftRequest.Line line : lines) {
                if (line == null || line.approverId() == null || line.apprTypeCode() == null
                        || !seen.add(line.approverId())) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
                items.add(new ApprovalSubmitRequest.Item(line.approverId(), line.apprTypeCode(), false));
            }
        }
        if (cc != null) {
            for (Long userId : cc) {
                if (userId == null || !seen.add(userId)) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
                items.add(new ApprovalSubmitRequest.Item(userId, "CC", false));
            }
        }
        return items;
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
