package com.ruda.wcp.module.devportal.catalog.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.MethodParameter;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.ErrorCode;
import com.ruda.wcp.module.devportal.DevPortalErrorCode;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.ApiEndpoint;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.ErrorCodeInfo;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.SwaggerInfo;
import com.ruda.wcp.module.devportal.support.service.DeveloperChecker;

import io.swagger.v3.oas.annotations.Operation;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.catalog.service.ApiCatalogService
 * 프로그램 목적: 개발자 포털 "API 명세"(DVP_API_DOC)를 위해 실제 등록된 API 와 오류 코드를 읽어 보여 준다.
 *  - 업무 설명: Spring 이 시작할 때 만든 요청 매핑(경로·HTTP 메서드·컨트롤러·메서드)과 @Operation 설명을 그대로 읽으므로
 *               문서를 따로 고치지 않아도 항상 현재 코드와 같다. 오류 코드는 ErrorCode 를 구현한 enum 을 스캔해 모은다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) API 목록(키워드·HTTP 메서드 필터)  2) 오류 코드 목록  3) Swagger UI 연결 정보
 * 코딩 순서 : ① 개발자 권한·환경 확인 → ② 요청 매핑 순회 → ③ /api/ 경로만 응답 변환 → ④ 정렬
 *  - 책임      : API·오류 코드 조회 (읽기 전용)
 *  - 허용 의존 : global(exception), module.devportal 내부
 *  - 보안      : 운영에서는 꺼 둔다(wcp.devportal.catalog.enabled=false). 요청·응답 값(데이터)은 읽지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@Transactional(readOnly = true) // 조회 전용
public class ApiCatalogService {

    private static final String API_PREFIX = "/api/";
    private static final String ERROR_CODE_PACKAGE = "com.ruda.wcp";

    private final RequestMappingHandlerMapping handlerMapping;
    private final DeveloperChecker developerChecker;
    private final boolean catalogEnabled;
    private final boolean swaggerEnabled;
    private final String swaggerPath;
    private final String contextPath;

    /** 오류 코드 목록은 시작 후 바뀌지 않으므로 처음 조회할 때 한 번만 스캔해 보관한다. */
    private volatile List<ErrorCodeInfo> errorCodeCache;

    /**
     * 메소드명 : ApiCatalogService
     * 하는 일  : API 카탈로그 서비스를 만든다. 스프링 MVC 핸들러 매핑(전체 API 목록의 원본)과 개발자 포털 설정값(카탈로그·Swagger 사용 여부, 경로)을 주입받는다.
     * @param handlerMapping 스프링 MVC 요청 매핑 정보
     * @param developerChecker 개발자 권한 확인
     */
    public ApiCatalogService(@Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping handlerMapping,
            DeveloperChecker developerChecker,
            @Value("${wcp.devportal.catalog.enabled:false}") boolean catalogEnabled,
            @Value("${springdoc.swagger-ui.enabled:false}") boolean swaggerEnabled,
            @Value("${springdoc.swagger-ui.path:/swagger-ui.html}") String swaggerPath,
            @Value("${server.servlet.context-path:}") String contextPath) {
        this.handlerMapping = handlerMapping;
        this.developerChecker = developerChecker;
        this.catalogEnabled = catalogEnabled;
        this.swaggerEnabled = swaggerEnabled;
        this.swaggerPath = swaggerPath;
        this.contextPath = contextPath;
    }

    /**
     * 메소드명 : getApis
     * 하는 일  : 등록된 /api/** 엔드포인트를 경로순으로 반환한다. 경로·컨트롤러·설명에 키워드가 있거나 메서드가 일치하면 포함한다.
     * @param keyword 검색어(없으면 전체)
     * @param method  HTTP 메서드(GET·POST ... 없으면 전체)
     * <pre>[사용처] CatalogController.getApis</pre>
     */
    public List<ApiEndpoint> getApis(String keyword, String method) {
        requireAccess();
        String word = StringUtils.lowerCase(StringUtils.trimToEmpty(keyword), Locale.ROOT);
        String httpMethod = StringUtils.upperCase(StringUtils.trimToEmpty(method), Locale.ROOT);
        List<ApiEndpoint> result = new ArrayList<>();
        for (Map.Entry<RequestMappingInfo, HandlerMethod> entry : handlerMapping.getHandlerMethods().entrySet()) {
            ApiEndpoint endpoint = toEndpoint(entry.getKey(), entry.getValue());
            if (endpoint != null && matches(endpoint, word, httpMethod)) {
                result.add(endpoint);
            }
        }
        result.sort(Comparator.comparing(ApiEndpoint::path).thenComparing(item -> String.join(",", item.methods())));
        return result;
    }

    /**
     * 메소드명 : getErrorCodes
     * 하는 일  : ErrorCode 를 구현한 모든 enum 의 오류 코드(코드·HTTP 상태·메시지)를 코드순으로 반환한다.
     * <pre>[사용처] CatalogController.getErrorCodes</pre>
     */
    public List<ErrorCodeInfo> getErrorCodes() {
        requireAccess();
        List<ErrorCodeInfo> cached = errorCodeCache;
        if (cached == null) {
            cached = scanErrorCodes();
            errorCodeCache = cached;
        }
        return cached;
    }

    /**
     * 메소드명 : getSwagger
     * 하는 일  : Swagger UI 주소(컨텍스트 경로 포함)와 사용 가능 여부를 반환한다.
     * <pre>[사용처] CatalogController.getSwagger</pre>
     */
    public SwaggerInfo getSwagger() {
        developerChecker.requireDeveloper("DVP_API_DOC");
        return new SwaggerInfo(swaggerEnabled, contextPath + swaggerPath);
    }

    // ------------------------------------------------------------------------
    // [내부] 요청 매핑 변환 · 오류 코드 스캔
    // ------------------------------------------------------------------------

    /**
     * 메소드명 : requireAccess
     * 하는 일  : 카탈로그 사용 가능 여부와 개발자 권한을 확인한다. 설정이 꺼져 있으면(운영 기본) 조회할 수 없다.
     * @throws BusinessException CATALOG_DISABLED, 개발자 권한 없음
     * <pre>
     *  [사용처] 카탈로그 조회 메서드 전체
     * </pre>
     */
    private void requireAccess() {
        developerChecker.requireDeveloper("DVP_API_DOC");
        if (!catalogEnabled) {
            throw new BusinessException(DevPortalErrorCode.CATALOG_DISABLED);
        }
    }

    /** /api/ 아래 매핑만 응답으로 만든다(정적 자원·문서 경로 제외). */
    private ApiEndpoint toEndpoint(RequestMappingInfo info, HandlerMethod handler) {
        Set<String> patterns = info.getPathPatternsCondition() == null ? Set.of() : info.getPathPatternsCondition().getPatternValues();
        List<String> apiPaths = patterns.stream().filter(path -> path.startsWith(API_PREFIX)).sorted().toList();
        if (apiPaths.isEmpty()) {
            return null;
        }
        List<String> methods = info.getMethodsCondition().getMethods().stream().map(Enum::name).sorted().toList();
        Operation operation = handler.getMethodAnnotation(Operation.class);
        List<String> parameters = new ArrayList<>();
        for (MethodParameter parameter : handler.getMethodParameters()) {
            String kind = kindOf(parameter);
            if (kind != null) {
                parameters.add(kind + " " + parameterName(parameter) + ": " + parameter.getParameterType().getSimpleName());
            }
        }
        return new ApiEndpoint(methods, String.join(", ", apiPaths), handler.getBeanType().getSimpleName(),
                handler.getMethod().getName(), operation == null ? "" : operation.summary(), parameters,
                handler.getMethod().getGenericReturnType().getTypeName().replaceAll("[a-z]+(\\.[a-z]+)*\\.", "").replace('$', '.'));
    }

    /** 화면 개발자가 알아야 하는 입력(경로 변수·쿼리 파라미터·본문)만 구분한다. 내부 객체(요청·응답)는 제외한다. */
    private String kindOf(MethodParameter parameter) {
        if (parameter.hasParameterAnnotation(PathVariable.class)) {
            return "path";
        }
        if (parameter.hasParameterAnnotation(RequestBody.class)) {
            return "body";
        }
        if (parameter.hasParameterAnnotation(RequestParam.class)) {
            return "query";
        }
        // @ModelAttribute 생략 형태(검색 조건 DTO 등)는 이름이 Request 로 끝나는 객체를 쿼리로 본다
        return parameter.getParameterType().getSimpleName().endsWith("Request") ? "query" : null;
    }

    /**
     * 파라미터 이름. 컴파일 옵션(-parameters)이 없으면 이름을 알 수 없으므로 어노테이션 이름, 그다음 타입 이름으로 대신한다.
     */
    private String parameterName(MethodParameter parameter) {
        String name = parameter.getParameterName();
        if (name != null) {
            return name;
        }
        PathVariable pathVariable = parameter.getParameterAnnotation(PathVariable.class);
        if (pathVariable != null && !pathVariable.name().isEmpty()) {
            return pathVariable.name();
        }
        RequestParam requestParam = parameter.getParameterAnnotation(RequestParam.class);
        if (requestParam != null && !requestParam.name().isEmpty()) {
            return requestParam.name();
        }
        return StringUtils.uncapitalize(parameter.getParameterType().getSimpleName());
    }

    /**
     * 메소드명 : matches
     * 하는 일  : 엔드포인트가 HTTP 메서드와 검색어(경로·컨트롤러·설명, 대소문자 무시)에 모두 맞는지 판단한다.
     * @param endpoint API 엔드포인트
     * @param word 소문자로 바꾼 검색어(빈 값이면 전체)
     * @param httpMethod HTTP 메서드(빈 값이면 전체)
     * @return 조건에 맞으면 true
     * <pre>
     *  [사용처] API 목록 검색
     * </pre>
     */
    private boolean matches(ApiEndpoint endpoint, String word, String httpMethod) {
        boolean methodMatch = httpMethod.isEmpty() || endpoint.methods().contains(httpMethod);
        boolean wordMatch = word.isEmpty()
                || endpoint.path().toLowerCase(Locale.ROOT).contains(word)
                || endpoint.controller().toLowerCase(Locale.ROOT).contains(word)
                || endpoint.summary().toLowerCase(Locale.ROOT).contains(word);
        return methodMatch && wordMatch;
    }

    /** classpath 에서 ErrorCode 를 구현한 enum 을 찾아 상수별 코드·상태·메시지를 모은다. */
    private List<ErrorCodeInfo> scanErrorCodes() {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false) {
            @Override
            protected boolean isCandidateComponent(org.springframework.beans.factory.annotation.AnnotatedBeanDefinition definition) {
                return true; // enum 은 기본 규칙에서 후보가 아니므로 직접 허용한다
            }
        };
        scanner.addIncludeFilter(new AssignableTypeFilter(ErrorCode.class));
        List<ErrorCodeInfo> result = new ArrayList<>();
        for (BeanDefinition definition : scanner.findCandidateComponents(ERROR_CODE_PACKAGE)) {
            try {
                Class<?> type = Class.forName(definition.getBeanClassName());
                if (type.isEnum()) {
                    for (Object constant : type.getEnumConstants()) {
                        ErrorCode error = (ErrorCode) constant;
                        result.add(new ErrorCodeInfo(error.getCode(), error.getStatus().value(), error.getMessage(), type.getSimpleName()));
                    }
                }
            } catch (ClassNotFoundException ex) {
                // 스캔 직후 클래스를 읽지 못하는 경우는 건너뛴다(명세 조회가 막히지 않게 한다)
            }
        }
        return result.stream().sorted(Comparator.comparing(ErrorCodeInfo::code)).collect(Collectors.toUnmodifiableList());
    }
}

/* ============================================================================
 * [코드 리뷰] API 명세 조회 서비스. 데이터 흐름: Controller → 권한·환경 확인 → RequestMappingHandlerMapping 순회 → 응답 변환.
 * - 보안 관련: 운영 비활성(설정), 개발자·관리자만, 읽기 전용(실제 호출은 하지 않는다) → SonarQube·ZAP 점검 대상(정보 노출 방지).
 * - TODO:[개선안] 요청·응답 필드 예시와 권한 정보는 OpenAPI(/v3/api-docs) 스키마와 연계하면 더 풍부하게 보여 줄 수 있다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) RequestMappingHandlerMapping: 스프링이 "어떤 주소가 어떤 컨트롤러 메서드로 가는지"를 보관한 표다. 이 표를 읽으면 현재 API 전체를 알 수 있다.
 * 2) 리플렉션: 실행 중에 클래스·메서드·어노테이션 정보를 읽는 기능이다. 문서를 손으로 쓰지 않고 코드에서 뽑아 낸다.
 * ============================================================================
 */
