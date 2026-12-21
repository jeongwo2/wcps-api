package com.ruda.wcp.module.operation.batch.service;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

import com.fasterxml.jackson.core.type.TypeReference;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.operation.batch.BatchErrorCode;
import com.ruda.wcp.module.operation.batch.dto.BatchAdminRequests.ParamDef;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.batch.service.BatchParamSupport
 * 프로그램 목적: 작업별 허용 실행 파라미터(param_schema_json) 저장 검증과 실행 시 값 검증
 *  - 업무 설명: 정의에 없는 키·필수 누락·형식 오류(DATE8 미래일 포함)를 거부한다. 개인정보로 보이는 키 이름과 run. 예약 키는 정의할 수 없다.
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class BatchParamSupport {

    public static final String RESERVED_PREFIX = "run.";
    private static final int MAX_PARAMS = 10;
    private static final int STR_MAX = 100;
    private static final Pattern NAME = Pattern.compile("^[A-Za-z][A-Za-z0-9_]{0,39}$");
    private static final Pattern INT = Pattern.compile("^-?[0-9]{1,9}$");
    private static final Pattern ENUM = Pattern.compile("^ENUM\\(([A-Z0-9_|]+)\\)$");
    private static final List<String> SENSITIVE = List.of("password", "passwd", "token", "secret", "rrn", "phone", "email");

    private BatchParamSupport() {
    }

    /** 정의 목록을 검증하고 JSON 문자열로 바꾼다(없으면 null). */
    public static String toJson(List<ParamDef> schema) {
        if (schema == null || schema.isEmpty()) {
            return null;
        }
        if (schema.size() > MAX_PARAMS) {
            throw new BusinessException(BatchErrorCode.INVALID_PARAM_SCHEMA);
        }
        java.util.Set<String> names = new java.util.HashSet<>();
        for (ParamDef p : schema) {
            String lower = p.name() == null ? "" : p.name().toLowerCase(Locale.ROOT);
            boolean bad = p.name() == null || !NAME.matcher(p.name()).matches() || lower.startsWith(RESERVED_PREFIX)
                    || SENSITIVE.stream().anyMatch(lower::contains) || !isKnownType(p.type()) || !names.add(p.name());
            if (bad) {
                throw new BusinessException(BatchErrorCode.INVALID_PARAM_SCHEMA);
            }
        }
        String json = JsonUtils.toJson(schema);
        if (json.length() > 1000) {
            throw new BusinessException(BatchErrorCode.INVALID_PARAM_SCHEMA);
        }
        return json;
    }

    /** 저장된 JSON 을 정의 목록으로 읽는다. 비어 있으면 빈 목록. */
    public static List<ParamDef> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        return JsonUtils.fromJson(json, new TypeReference<List<ParamDef>>() { });
    }

    /**
     * 실행 요청 값 검증. 반환 Map 은 입력 순서를 유지하며 검증을 통과한 값만 담는다.
     * @throws BusinessException BAT_009 (메시지에 문제 키 이름만 담고 값은 담지 않는다)
     */
    public static Map<String, String> validate(List<ParamDef> schema, Map<String, String> params) {
        Map<String, String> in = params == null ? Map.of() : params;
        Map<String, ParamDef> allow = new LinkedHashMap<>();
        schema.forEach(p -> allow.put(p.name(), p));
        Map<String, String> out = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : in.entrySet()) {
            ParamDef def = allow.get(e.getKey());
            if (def == null || e.getKey().startsWith(RESERVED_PREFIX)) {
                throw invalid("허용되지 않은 키: " + safeKey(e.getKey()));
            }
            if (!matchesType(def.type(), e.getValue())) {
                throw invalid("형식 오류: " + def.name());
            }
            out.put(e.getKey(), e.getValue());
        }
        for (ParamDef p : schema) {
            if (p.required() && !out.containsKey(p.name())) {
                throw invalid("필수 누락: " + p.name());
            }
        }
        return out;
    }

    private static BusinessException invalid(String detail) {
        return new BusinessException(BatchErrorCode.INVALID_PARAM, BatchErrorCode.INVALID_PARAM.getMessage() + " (" + detail + ")");
    }

    private static String safeKey(String key) {
        return key.length() > 40 ? key.substring(0, 40) : key;
    }

    private static boolean isKnownType(String type) {
        return "DATE8".equals(type) || "INT".equals(type) || "STR".equals(type) || (type != null && ENUM.matcher(type).matches());
    }

    private static boolean matchesType(String type, String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return switch (type) {
            case "DATE8" -> DateTimeUtils.parseDate(value).filter(d -> !d.isAfter(LocalDate.now(DateTimeUtils.ZONE_SEOUL))).isPresent()
                    && value.length() == 8;
            case "INT" -> INT.matcher(value).matches();
            case "STR" -> value.length() <= STR_MAX;
            default -> {
                var m = ENUM.matcher(type);
                yield m.matches() && List.of(m.group(1).split("\\|")).contains(value);
            }
        };
    }
}
