package com.ruda.wcp.module.operation.integration.service;

import java.net.URI;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.*;
import com.fasterxml.jackson.databind.node.*;
import com.ruda.wcp.global.exception.*;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.operation.integration.dto.InterfaceDtos.*;
import com.ruda.wcp.module.operation.integration.mapper.InterfaceMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import lombok.RequiredArgsConstructor;
import com.ruda.wcp.global.validation.YesNo;

/** 관리자 전용 연계 관제. 성공 레코드는 재처리하지 않으며 실행 접수와 성공 완료를 구분한다. */
@Service @RequiredArgsConstructor @Transactional(readOnly = true)
public class InterfaceService {
    private final InterfaceMapper mapper;
    private final AdministratorChecker checker;
    private final List<InterfaceExecutionPort> ports;
    private final ApplicationEventPublisher events;
    private final ObjectMapper json;
    private static final Set<String> CODES = Set.of("HR", "GW", "ATT", "ERP", "SSO");

    private boolean ready(String code) { return ports.stream().filter(p -> code.equals(p.systemCode())).count() == 1; }
    private void requireSource(String code) {
        if (!CODES.contains(code)) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        var row = mapper.lockSource(code);
        if (row == null || !YesNo.Y.equals(row.getString("enabledYn")) || !ready(code)) throw new BusinessException(CommonErrorCode.CONFLICT);
    }
    public List<Source> sources() {
        checker.requireAdministrator();
        return mapper.sources().stream().map(r -> new Source(r.getString("systemCode"), r.getString("systemName"),
                r.getString("syncMode"), r.getString("lastStatus", "UNKNOWN"), r.getLocalDateTime("lastAt"),
                r.getLong("failures", 0L), r.getInt("retryLimit", 3), YesNo.Y.equals(r.getString("enabledYn")), ready(r.getString("systemCode")))).toList();
    }
    public PageResponse<Run> search(Search search) {
        checker.requireAdministrator();
        if (!DateTimeUtils.isValidPeriod(search.getFromDate(), search.getToDate(), 31)) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        return PageResponse.of(mapper.runs(search).stream().map(this::runOf).toList(), mapper.count(search), search);
    }
    private Run runOf(CamelHashMap r) {
        return new Run(r.getLong("runId"), r.getString("systemCode"), r.getString("systemName"), r.getString("jobCode"),
                r.getString("jobName"), r.getString("direction"), r.getString("transactionId"), r.getLocalDateTime("createdAt"), r.getString("statusCode"),
                r.getLong("totalCount", 0L), r.getLong("successCount", 0L), r.getLong("failedCount", 0L), r.getLong("pendingCount", 0L),
                r.getInt("attempts", 0), r.getInt("retryLimit", 3));
    }
    public Detail detail(long id) {
        checker.requireAdministrator();
        var row = mapper.run(id);
        if (row == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        boolean available = ready(row.getString("systemCode")) && YesNo.Y.equals(row.getString("enabledYn"));
        var records = mapper.records(id);
        return new Detail(runOf(row), safeUrl(row.getString("requestUrl")), row.getString("errorCode", ""),
                row.getString("errorCode", "").equals("E504") ? "원천 시스템 응답 시간 초과" : "실패 상세는 Trace ID와 실패 레코드를 기준으로 확인하세요.",
                row.getString("traceId", ""), maskedPayload(row.getString("requestPayload")), maskedPayload(row.getString("responsePayload")),
                records.stream().limit(100).map(r -> new RecordItem(r.getLong("recordId"), "***" + r.getLong("recordId"), r.getString("statusCode"),
                        r.getInt("attempts", 0), available && "FAILED".equals(r.getString("statusCode")) && r.getInt("attempts", 0) < row.getInt("retryLimit", 3))).toList(),
                mapper.attempts(id).stream().map(r -> new Attempt(r.getString("commandType"), r.getString("statusCode"),
                        r.getLocalDateTime("createdAt"), MaskingUtils.maskName(r.getString("createdBy")))).toList(), available, records.size() > 100);
    }
    private String safeUrl(String value) {
        if (value == null) return "미등록";
        try { URI u = URI.create(value); return Set.of("http", "https").contains(u.getScheme())
                ? new URI(u.getScheme(), null, u.getHost(), u.getPort(), u.getPath(), null, null).toString() : "미등록"; }
        catch (Exception ex) { return "미등록"; }
    }
    /** 기본 거부 마스킹. 알려진 상태·시각 외 값은 공개하지 않으며 원본 전문을 복사할 경로가 없다. */
    public JsonNode maskedPayload(String value) {
        if (value == null || value.length() > 65536) return TextNode.valueOf("전문 미제공 또는 표시 상한 초과");
        try { return mask(json.readTree(value), "", 0); }
        catch (Exception ex) { return TextNode.valueOf("안전하게 표시할 수 없는 전문입니다."); }
    }
    private JsonNode mask(JsonNode node, String key, int depth) {
        if (node == null || depth > 8) return TextNode.valueOf("[마스킹]");
        if (node.isObject()) {
            ObjectNode result = json.createObjectNode();
            var fields = node.fields(); int count = 0;
            while (fields.hasNext() && count++ < 50) { var f = fields.next(); String name = f.getKey().matches("[A-Za-z0-9_]{1,60}") ? f.getKey() : "maskedField";
                result.set(name, mask(f.getValue(), name, depth + 1)); }
            return result;
        }
        if (node.isArray()) { ArrayNode result = json.createArrayNode(); for (int i = 0; i < Math.min(20, node.size()); i++) result.add(mask(node.get(i), key, depth + 1)); return result; }
        String text = node.asText();
        if (key.equals("status") && Set.of("APPROVED", "REJECTED", "PENDING", "FAILED", "SUCCESS", "COMPLETED", "CANCELED").contains(text)) return TextNode.valueOf(text);
        if (key.equals("errorCode") && text.matches("[A-Z_]{1,20}[0-9]{1,5}")) return TextNode.valueOf(text);
        if (Set.of("timestamp", "approvedAt").contains(key) && text.matches("[0-9T:.+Z -]{1,35}")) return TextNode.valueOf(text);
        return TextNode.valueOf("[마스킹]");
    }
    private Receipt repeated(String id, String actor, String spec) {
        var existing = mapper.request(id);
        if (existing == null) return null;
        if (!actor.equals(existing.getString("createdBy")) || !spec.equals(existing.getString("requestSpec"))) throw new BusinessException(CommonErrorCode.CONFLICT);
        return new Receipt(id, existing.getInt("acceptedCount", 0), "REQUESTED");
    }
    /** 행 잠금과 조건부 갱신으로 성공·대기 레코드의 재접수를 차단한다. 최대 100개 실패 레코드만 원자적으로 접수한다. */
    @Transactional
    public Receipt retry(Retry body) {
        String actor = checker.requireAdministrator();
        List<Long> runs = body.runIds() == null ? List.of() : body.runIds().stream().distinct().sorted().toList();
        List<Long> records = body.recordIds() == null ? List.of() : body.recordIds().stream().distinct().sorted().toList();
        String spec = "RETRY:" + runs + ":" + records;
        var previous = repeated(body.requestId(), actor, spec);
        if (previous != null) return previous;
        // 레코드 잠금 순서는 항상 PK 오름차순. 잠금 후 다시 FAILED·시도 횟수를 확인한다.
        var parents = runs.isEmpty() ? mapper.parentRuns(records) : runs;
        if (parents.isEmpty() || mapper.lockRuns(parents).size() != parents.size()) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        var selected = mapper.lockRecords(runs, records);
        if (selected.isEmpty() || selected.size() > 100 || (!records.isEmpty() && selected.size() != records.size())) throw new BusinessException(CommonErrorCode.CONFLICT);
        var systems = selected.stream().map(r -> r.getString("systemCode")).distinct().sorted().toList();
        systems.forEach(this::requireSource);
        for (var row : selected) {
            if (!"FAILED".equals(row.getString("statusCode")) || row.getInt("attempts", 0) >= row.getInt("retryLimit", 3)) throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        mapper.insertRequest(body.requestId(), actor, spec, selected.size());
        for (var row : selected) {
            long recordId = row.getLong("recordId");
            if (mapper.reserve(recordId) != 1) throw new BusinessException(CommonErrorCode.CONFLICT);
            mapper.command(UUID.randomUUID().toString(), body.requestId(), row.getString("systemCode"), recordId, "RETRY", actor);
        }
        selected.stream().map(r -> r.getLong("runId")).distinct().forEach(mapper::markRun);
        events.publishEvent(new InterfaceDispatch.Queued(body.requestId(), systems));
        return new Receipt(body.requestId(), selected.size(), "REQUESTED");
    }
    @Transactional
    public Receipt sync(String code, Trigger body) {
        String actor = checker.requireAdministrator();
        String spec = "SYNC:" + code;
        var previous = repeated(body.requestId(), actor, spec);
        if (previous != null) return previous;
        requireSource(code);
        if (mapper.pendingSource(code) > 0) throw new BusinessException(CommonErrorCode.CONFLICT);
        mapper.insertRequest(body.requestId(), actor, spec, 1);
        mapper.command(UUID.randomUUID().toString(), body.requestId(), code, null, "SYNC", actor);
        events.publishEvent(new InterfaceDispatch.Queued(body.requestId(), List.of(code)));
        return new Receipt(body.requestId(), 1, "REQUESTED");
    }
    public Connection test(String code) {
        checker.requireAdministrator();
        if (!CODES.contains(code) || !ready(code) || mapper.sources().stream().noneMatch(r -> code.equals(r.getString("systemCode")) && YesNo.Y.equals(r.getString("enabledYn")))) throw new BusinessException(CommonErrorCode.CONFLICT);
        boolean result = ports.stream().filter(p -> p.systemCode().equals(code)).findFirst().orElseThrow().testConnection();
        return new Connection(result ? "NORMAL" : "DOWN", result ? "연결 확인 완료" : "연결 확인 실패");
    }
}
