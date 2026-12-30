package com.ruda.wcp.module.devportal.catalog.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.devportal.catalog.dto.ApiSpecDtos;
import com.ruda.wcp.module.devportal.catalog.dto.ApiSpecDtos.Detail;
import com.ruda.wcp.module.devportal.catalog.dto.ApiSpecDtos.MapState;
import com.ruda.wcp.module.devportal.catalog.dto.ApiSpecDtos.Route;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.ApiEndpoint;
import com.ruda.wcp.module.devportal.catalog.mapper.ApiSpecMapper;
import com.ruda.wcp.module.devportal.support.service.DevEnvironment;
import com.ruda.wcp.module.devportal.support.dto.DevPage;

import lombok.RequiredArgsConstructor;

/** 저장된 권한 경로와 현재 애플리케이션에 등록된 경로를 대조한다. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ApiSpecService {
    private static final Pattern PATH_VARIABLE = Pattern.compile("[{][^{}]+[}]");
    private static final Comparator<Route> ORDER = Comparator.comparing(Route::apiPath)
            .thenComparing(Route::httpMethod).thenComparing(Route::apiId, Comparator.nullsLast(Comparator.naturalOrder()));

    private final ApiCatalogService runtime;
    private final ApiSpecMapper mapper;
    private final DevEnvironment environment;

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Value("${springdoc.api-docs.path:/v3/api-docs}")
    private String apiDocsPath;

    public DevPage<Route> getApis(PageCondition page, String module, String method, MapState state, String query,
            String specStatus, String sort) {
        List<Route> routes = snapshot().stream().map(Detail::route)
                .filter(row -> StringUtils.isBlank(module) || row.moduleCode().equalsIgnoreCase(module))
                .filter(row -> StringUtils.isBlank(method) || row.httpMethod().equals(method))
                .filter(row -> state == null || row.mapState() == state)
                .filter(row -> StringUtils.isBlank(specStatus) || row.specStatusCode().equals(specStatus))
                .filter(row -> StringUtils.isBlank(query) || StringUtils.containsIgnoreCase(row.apiPath(), query)
                        || StringUtils.containsIgnoreCase(row.apiNm(), query) || StringUtils.containsIgnoreCase(row.progCode(), query))
                .sorted("api_path,desc".equals(sort) ? ORDER.reversed() : ORDER).toList();
        return DevPage.slice(routes, page);
    }

    public Detail getApi(Long apiId) {
        return snapshot().stream().filter(row -> apiId.equals(row.route().apiId())).findFirst()
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    public Detail getUnmapped(String method, String path) {
        String routePath = stripContext(path);
        return snapshot().stream().filter(row -> row.route().mapState() == MapState.UNMAPPED
                && method.equals(row.route().httpMethod()) && routePath.equals(row.route().apiPath())).findFirst()
                .orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
    }

    public ApiSpecDtos.Modules modules() {
        List<Route> rows = snapshot().stream().map(Detail::route).toList();
        Map<String, Long> counts = rows.stream()
                .collect(Collectors.groupingBy(Route::moduleCode, TreeMap::new, Collectors.counting()));
        List<ApiSpecDtos.Module> modules = counts.entrySet().stream()
                .map(entry -> new ApiSpecDtos.Module(entry.getKey(), entry.getValue())).toList();
        return new ApiSpecDtos.Modules(environment.code(), Instant.now(), modules,
                new ApiSpecDtos.Drift(countState(rows, MapState.UNMAPPED), countState(rows, MapState.NOT_IMPL),
                        rows.stream().filter(row -> "NO_SPEC".equals(row.specStatusCode())).count(),
                        countState(rows, MapState.DISABLED)));
    }

    public DevPage<ApiSpecDtos.Error> errors(PageCondition page, String prefix, String query) {
        return DevPage.slice(runtime.getErrorCodes().stream()
                .filter(code -> StringUtils.isBlank(prefix) || code.code().startsWith(prefix))
                .filter(code -> StringUtils.isBlank(query) || StringUtils.containsIgnoreCase(code.code(), query)
                        || StringUtils.containsIgnoreCase(code.message(), query))
                .map(code -> new ApiSpecDtos.Error(code.code(), code.status(), code.message(), code.source())).toList(), page);
    }

    public ApiSpecDtos.Swagger swagger() {
        var info = runtime.getSwagger();
        String env = environment.code();
        boolean enabled = info.enabled() && !"PRD".equals(env);
        return new ApiSpecDtos.Swagger(enabled, env, enabled ? info.url() : null, enabled ? contextPath + apiDocsPath : null,
                enabled && "DEV".equals(env), enabled ? info.url() : null);
    }

    private List<Detail> snapshot() {
        Map<RouteKey, RuntimeRoute> live = new LinkedHashMap<>();
        for (ApiEndpoint endpoint : runtime.getApis(null, null)) {
            for (String path : endpoint.path().split(", ")) {
                for (String method : endpoint.methods()) {
                    live.putIfAbsent(key(method, path), new RuntimeRoute(method, path, endpoint));
                }
            }
        }
        var matched = new HashSet<RouteKey>();
        var result = new ArrayList<Detail>();
        for (CamelHashMap row : mapper.selectRoutes()) {
            String path = stripContext(row.getString("apiPath"));
            String method = row.getString("httpMethod");
            RouteKey key = key(method, path);
            RuntimeRoute actual = live.get(key);
            matched.add(key);
            result.add(detail(row, method, actual == null ? path : actual.path(), actual));
        }
        live.forEach((key, row) -> {
            if (!matched.contains(key)) {
                result.add(detail(null, row.method(), row.path(), row));
            }
        });
        return result;
    }

    private Detail detail(CamelHashMap row, String method, String path, RuntimeRoute actual) {
        ApiEndpoint endpoint = actual == null ? null : actual.endpoint();
        String summary = endpoint == null ? "" : endpoint.summary();
        String status = summary.isBlank() ? "NO_SPEC" : "AUTO";
        String use = row == null ? "Y" : row.getString("useYn");
        String module = row == null ? null : StringUtils.trimToNull(row.getString("bizCd"));
        MapState state = row == null ? MapState.UNMAPPED
                : "N".equals(use) ? MapState.DISABLED : actual == null ? MapState.NOT_IMPL : MapState.MAPPED;
        Route route = new Route(row == null ? null : row.getLong("mapId"), method, path,
                StringUtils.defaultIfBlank(summary, row == null ? path : row.getString("progNm")),
                module == null ? moduleForPath(path) : module.toLowerCase(Locale.ROOT),
                row == null ? null : row.getString("actionCd"), row == null ? null : row.getString("progCode"),
                status, state, use);
        var program = row == null ? null : new ApiSpecDtos.Program(row.getLong("progId"), row.getString("progCode"), row.getString("progNm"));
        return new Detail(route, program, new ApiSpecDtos.Spec(summary, status),
                new ApiSpecDtos.Fields(endpoint == null ? List.of() : endpoint.parameters()),
                new ApiSpecDtos.Fields(endpoint == null ? List.of() : List.of(endpoint.returnType())),
                endpoint == null ? null : new ApiSpecDtos.Operation(endpoint.handler(), endpoint.controller()),
                row == null ? "프로그램 관리에서 API 경로와 권한을 연결해 주세요." : null);
    }

    private long countState(List<Route> rows, MapState state) {
        return rows.stream().filter(row -> state == row.mapState()).count();
    }

    private RouteKey key(String method, String path) {
        return new RouteKey(method, PATH_VARIABLE.matcher(path).replaceAll("{}"));
    }

    private String stripContext(String path) {
        return !contextPath.isEmpty() && path.startsWith(contextPath + "/") ? path.substring(contextPath.length()) : path;
    }

    private String moduleForPath(String path) {
        String[] segments = path.split("/");
        return segments.length > 2 ? segments[2] : "api";
    }

    private record RouteKey(String method, String path) {
    }

    private record RuntimeRoute(String method, String path, ApiEndpoint endpoint) {
    }
}
