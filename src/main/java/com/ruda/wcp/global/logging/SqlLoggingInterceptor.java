package com.ruda.wcp.global.logging;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.apache.ibatis.executor.Executor;
import org.apache.ibatis.mapping.BoundSql;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.mapping.ParameterMapping;
import org.apache.ibatis.mapping.ParameterMode;
import org.apache.ibatis.mapping.SqlCommandType;
import org.apache.ibatis.plugin.Interceptor;
import org.apache.ibatis.plugin.Intercepts;
import org.apache.ibatis.plugin.Invocation;
import org.apache.ibatis.plugin.Signature;
import org.apache.ibatis.reflection.MetaObject;
import org.apache.ibatis.session.Configuration;
import org.apache.ibatis.session.ResultHandler;
import org.apache.ibatis.session.RowBounds;
import org.apache.ibatis.type.TypeHandlerRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.logging.SqlLoggingInterceptor
 * 프로그램 목적: 실행 SQL 의 물음표(?) 자리에 실제 파라미터 값을 채우고, 매퍼 XML 에 쓴 원문 레이아웃
 *               (컬럼별 줄·/* 설명 *&#47; 주석 포함)을 그대로 살려 SLF4J(DEBUG)로 남기는 MyBatis 플러그인.
 *               (데이터소스 프록시 없이, SLF4J + Logback 파이프라인으로 로그를 일원화한다)
 *  - 업무 설명: 로그는 이 로거(DEBUG)일 때만 출력된다. local/dev(com.ruda.wcp=DEBUG)는 기본 ON, prod(INFO)는 OFF.
 * ----------------------------------------------------------------------------
 *  - 책임      : MyBatis 실행 SQL 을 '값이 바인딩된 뒤 절 단위로 정렬된' 형태로 로깅 (디버깅용)
 *  - 허용 의존 : MyBatis(ibatis), SLF4J / 업무(module)·DB 접근 금지
 *  - 변경 영향 : 모든 Mapper 쿼리 로그(DEBUG). 운영(prod)은 레벨 INFO 라 동작하지 않음
 * ----------------------------------------------------------------------------
 * 주요 기능 : 1) DEBUG 가 아니면 즉시 통과(오버헤드 0)  2) ? 자리에 값 치환  3) 원문 줄바꿈·주석 유지(빈 줄·공통 들여쓰기만 정리)  4) 요약 헤더
 * 코딩 순서 : ① @Intercepts(update·query) → ② BoundSql 조회 → ③ 파라미터 값 해석 → ④ 값 치환(bindSql, 주석·리터럴 안의 ? 제외) → ⑤ 정리(tidy)
 * ----------------------------------------------------------------------------
 * 변경이력
 * ----------------------------------------------------------------------------
 * 2026.11.18  WCPS    요약 헤더에 결과 건수(조회 N건·반영 N건) 추가
 * 2026.11.18  WCPS    원문 레이아웃·컬럼 주석 유지 방식으로 변경, LogMapper.insertSysLog 로그 제외
 * 2026.11.13  WCPS    SQL 로그 출력 형식 변경(포맷 SQL + 요약 헤더, 한국 개발자 선호 스타일)
 * 2026.11.12  WCPS    최초작성 (p6spy 제거 후 대체)
 * ============================================================================
 */
@Intercepts({
        @Signature(type = Executor.class, method = "update", args = {MappedStatement.class, Object.class}),
        @Signature(type = Executor.class, method = "query",
                args = {MappedStatement.class, Object.class, RowBounds.class, ResultHandler.class})
})
@Component // MyBatis 가 Interceptor 타입 Bean 을 자동으로 플러그인에 등록 (mybatis-spring-boot-starter)
public class SqlLoggingInterceptor implements Interceptor {

    private static final Logger log = LoggerFactory.getLogger(SqlLoggingInterceptor.class);
    private static final long NANOS_PER_MILLI = 1_000_000L;
    private static final char NEWLINE = (char) 10;
    private static final char QUOTE = (char) 39; // 작은따옴표
    /** SQL 로그에서 제외할 쿼리('클래스.메서드'). 요청마다 START/END 로 2건씩 쌓여 화면 쿼리가 묻히는 시스템 로그 INSERT */
    // 인증·세션 조회에는 로그인 ID가 바인딩되므로 관련 Mapper 전체를 DEBUG SQL 로그에서 제외한다.
    // 문의 본문·제목·검색어도 local/dev DEBUG에서 값이 바인딩된 SQL 로그에 남기지 않는다.
    private static final Set<String> SENSITIVE_MAPPERS = Set.of(
            "AuthMapper", "AdminAccessMapper", "UserIdMapper", "DeveloperAccessMapper");
    private static final Set<String> SKIP_STATEMENTS = Set.of("LogMapper.insertSysLog", "PersonalScheduleMapper.insert",
            "InquiryMapper.insertInquiry", "InquiryMapper.updateInquiry", "InquiryMapper.selectInquiries", "InquiryMapper.countInquiries",
            "AccountRequestMapper.insertRequest", "AccountRequestMapper.countRecentByEmail",
            "AccountRequestMapper.countRequests", "AccountRequestMapper.selectRequests",
            "AccountRequestMapper.selectRequest", "AccountRequestMapper.lockRequestStatus",
            "AccountRequestMapper.updateRequestStatus", "AccountRequestMapper.deleteClosedBefore",
            "ServiceRequestMapper.insert", "ServiceRequestMapper.selectMine", "ServiceRequestMapper.selectOpen",
            "ServiceRequestMapper.lockById", "ServiceRequestMapper.selectById", "ServiceRequestMapper.cancel",
            "ServiceRequestMapper.decide", "AppNotificationMapper.insertInbox",
            "OpsStatusMapper.save", "OpsStatusMapper.audit",
            "InterfaceMapper.count", "InterfaceMapper.runs",
            "DepartmentMapper.members", "DepartmentMapper.memberCount", "DepartmentMapper.insertDepartment", "DepartmentMapper.updateDepartment",
            "UserMapper.insertUser", "UserMapper.updateUser", "UserMapper.resetPassword", "UserMapper.selectUserList", "UserMapper.countUserList",
            "UserMapper.selectUserExportList", "UserMapper.countExternalNo", "UserMapper.availableStaffNumber", "UserMapper.auditRevocations",
            "LogMapper.insertLoginHistory", "LogMapper.insertPersonalDataAccessLog"); // 개인정보·검색어·해시·사유는 DEBUG에도 출력하지 않는다.

    /**
     * 메소드명 : intercept
     * 하는 일  : DEBUG 일 때만, 쿼리 실행을 감싸 '요약 헤더 + 정렬된 바인딩 SQL' 을 로깅 (로깅 실패가 업무를 막지 않음)
     * @param invocation MyBatis 호출 정보 (args[0]=MappedStatement, args[1]=파라미터)
     * @return 원래 실행 결과
     * @throws Throwable 원래 쿼리 실행 예외
     */
    @Override
    public Object intercept(Invocation invocation) throws Throwable {
        if (!log.isDebugEnabled()) {
            return invocation.proceed(); // 운영 등 DEBUG 가 아니면 아무 일도 하지 않는다
        }
        MappedStatement target = (MappedStatement) invocation.getArgs()[0];
        String statementId = shortId(target.getId());
        int separator = statementId.indexOf('.');
        String mapperName = separator < 0 ? statementId : statementId.substring(0, separator);
        if (SENSITIVE_MAPPERS.contains(mapperName) || SKIP_STATEMENTS.contains(statementId)) {
            return invocation.proceed(); // 인증 입력값과 민감정보는 SQL 로그에 남기지 않는다.
        }
        long start = System.nanoTime();
        Object result = null;
        boolean failed = true; // 쿼리가 예외로 끝나면 건수 대신 '실패' 로 표시
        try {
            result = invocation.proceed();
            failed = false;
            return result;
        } finally {
            // [주의] 로그 생성 실패가 업무 트랜잭션에 영향을 주지 않도록 모든 예외를 삼킨다
            try {
                MappedStatement ms = (MappedStatement) invocation.getArgs()[0];
                Object parameter = invocation.getArgs().length > 1 ? invocation.getArgs()[1] : null;
                long elapsedMs = (System.nanoTime() - start) / NANOS_PER_MILLI;
                // [변경 2026.11.18] 요약 헤더에 결과 건수 추가: 조회는 '조회 N건', 등록·수정·삭제는 '반영 N건'
                log.debug("[SQL] {} ({}ms, {})\n{}", shortId(ms.getId()), elapsedMs, resultSummary(ms, result, failed), bindSql(ms, parameter));
            } catch (RuntimeException e) {
                log.debug("SQL 로깅 생략(원인: {})", e.getClass().getSimpleName());
            }
        }
    }

    /** 요약 헤더용 결과 건수. SELECT 는 목록 크기(COUNT 쿼리는 1건), INSERT·UPDATE·DELETE 는 반영된 행 수. */
    private String resultSummary(MappedStatement ms, Object result, boolean failed) {
        if (failed) {
            return "실패";
        }
        if (ms.getSqlCommandType() == SqlCommandType.SELECT) {
            return "조회 " + (result instanceof Collection<?> rows ? rows.size() : 0) + "건";
        }
        return "반영 " + (result instanceof Integer count ? count : 0) + "건";
    }

    /** 매퍼 전체 경로에서 '클래스.메서드' 두 조각만 남겨 헤더를 짧게 (예: ...LogMapper.insertSysLog → LogMapper.insertSysLog). */
    private String shortId(String statementId) {
        int method = statementId.lastIndexOf('.');
        if (method <= 0) {
            return statementId;
        }
        int clazz = statementId.lastIndexOf('.', method - 1);
        return clazz < 0 ? statementId : statementId.substring(clazz + 1);
    }

    /**
     * 메소드명 : bindSql
     * 하는 일  : 실행 SQL 의 ? 를 실제 값으로 치환한다. 매퍼 XML 에 쓴 줄바꿈·들여쓰기·/* 컬럼 설명 *&#47; 주석은 그대로 둔다
     *            (실무에서 DB 도구에 붙여 넣어 바로 실행하고, 컬럼 설명도 함께 읽을 수 있게 한다).
     * [주의]  : 주석(/* *&#47;, --)과 문자열 리터럴 안의 ? 는 파라미터 자리가 아니므로 건너뛴다.
     */
    private String bindSql(MappedStatement ms, Object parameter) {
        Configuration config = ms.getConfiguration();
        BoundSql boundSql = ms.getBoundSql(parameter);
        String sql = boundSql.getSql();

        List<ParameterMapping> mappings = boundSql.getParameterMappings();
        if (mappings.isEmpty()) {
            return tidy(sql); // 파라미터가 없으면 값 치환 없이 정리만
        }
        TypeHandlerRegistry registry = config.getTypeHandlerRegistry();
        Object parameterObject = boundSql.getParameterObject();

        // ? 를 앞에서부터 하나씩 찾아 값으로 바꾼다 (replaceAll 대신 인덱스 치환 → 값에 $·\ 가 있어도 안전)
        StringBuilder result = new StringBuilder(sql.length() + 64);
        int cursor = 0;
        for (ParameterMapping mapping : mappings) {
            if (mapping.getMode() == ParameterMode.OUT) {
                continue;
            }
            int mark = nextPlaceholder(sql, cursor);
            if (mark < 0) {
                break;
            }
            result.append(sql, cursor, mark).append(format(resolve(config, boundSql, parameterObject, registry, mapping)));
            cursor = mark + 1;
        }
        result.append(sql.substring(cursor));
        return tidy(result.toString());
    }

    /** from 이후 첫 번째 파라미터 자리 ? 의 위치. 블록 주석·한 줄 주석·문자열 리터럴 안의 ? 는 건너뛴다. 없으면 -1. */
    private int nextPlaceholder(String sql, int from) {
        int i = from;
        int length = sql.length();
        while (i < length) {
            char ch = sql.charAt(i);
            if (ch == '/' && i + 1 < length && sql.charAt(i + 1) == '*') {
                int end = sql.indexOf("*/", i + 2);
                i = end < 0 ? length : end + 2;
            } else if (ch == '-' && i + 1 < length && sql.charAt(i + 1) == '-') {
                int end = sql.indexOf(NEWLINE, i);
                i = end < 0 ? length : end + 1;
            } else if (ch == QUOTE) {
                i = skipLiteral(sql, i);
            } else if (ch == '?') {
                return i;
            } else {
                i++;
            }
        }
        return -1;
    }

    /** 작은따옴표 리터럴('...', 내부 '' 포함)의 끝 다음 위치. */
    private int skipLiteral(String sql, int start) {
        int i = start + 1;
        int length = sql.length();
        while (i < length) {
            if (sql.charAt(i) == QUOTE) {
                if (i + 1 < length && sql.charAt(i + 1) == QUOTE) {
                    i += 2;
                    continue;
                }
                return i + 1;
            }
            i++;
        }
        return length;
    }

    /**
     * 메소드명 : tidy
     * 하는 일  : 원문 레이아웃은 유지하되 보기 좋게 정리한다 - 줄 끝 공백 제거, 빈 줄 제거, 공통 들여쓰기 제거.
     *            (동적 SQL 의 if/where 가 남기는 빈 줄·과한 들여쓰기만 정리하고 컬럼별 줄·주석은 손대지 않는다)
     */
    private String tidy(String sql) {
        List<String> lines = new ArrayList<>();
        int common = Integer.MAX_VALUE;
        for (String raw : sql.split("\\R")) {
            String line = raw.stripTrailing();
            if (line.isBlank()) {
                continue;
            }
            lines.add(line);
            common = Math.min(common, line.length() - line.stripLeading().length());
        }
        StringBuilder out = new StringBuilder(sql.length());
        for (String line : lines) {
            if (out.length() > 0) {
                out.append(NEWLINE);
            }
            out.append(line, common, line.length());
        }
        return out.toString();
    }

    /** 파라미터 매핑 하나의 실제 값을 꺼낸다 (동적 추가 파라미터 > 단일 타입 > 프로퍼티 경로 순). */
    private Object resolve(Configuration config, BoundSql boundSql, Object parameterObject,
            TypeHandlerRegistry registry, ParameterMapping mapping) {
        String property = mapping.getProperty();
        if (boundSql.hasAdditionalParameter(property)) {
            return boundSql.getAdditionalParameter(property);
        }
        if (parameterObject == null) {
            return null;
        }
        if (registry.hasTypeHandler(parameterObject.getClass())) {
            return parameterObject; // 파라미터가 단일 값(Long·String 등)
        }
        MetaObject metaObject = config.newMetaObject(parameterObject);
        return metaObject.hasGetter(property) ? metaObject.getValue(property) : null;
    }

    /** 값 → SQL 표기. 숫자·불리언은 그대로, 그 외는 작은따옴표로 감싸고 내부 따옴표는 이스케이프. */
    private String format(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof Number || value instanceof Boolean) {
            return value.toString();
        }
        return "'" + value.toString().replace("'", "''") + "'";
    }
}

/* ============================================================================
 * [코드 리뷰] 바인딩 SQL 로깅 플러그인. 데이터 흐름: Mapper 실행 → 인터셉터 → 값 치환(bindSql) → 정리(tidy) → SLF4J(DEBUG) → Logback.
 * - 출력 형식: '[SQL] 매퍼.메서드 (nms)' 요약 헤더 1줄 + 매퍼 XML 원문 그대로의 SQL(컬럼별 줄·/* 설명 *&#47; 유지).
 * - 콘솔(local/dev)에서는 여러 줄로 보기 좋게 출력된다. 파일(JSON) 로그에서는 message 필드에 \n 으로 이스케이프되어 한 레코드로 담긴다.
 * - 보안[주의]: 바인딩 값에는 개인정보(이름·이메일 등)가 포함될 수 있다. 운영(prod)은 INFO 라 출력되지 않고, local/dev 디버깅 전용이다.
 * - TODO:[개선안] 개인정보 보호가 필요한 환경에서는 MaskingUtils 로 값 마스킹 옵션 추가 검토.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) MyBatis 플러그인(@Intercepts) : Executor 의 쿼리 실행을 감싸 공통 기능(로깅)을 끼워 넣는다. AOP 와 비슷하다.
 * 2) 자리표시자 탐색 : 주석·문자열 안의 ? 는 파라미터가 아니므로 건너뛰며 ? 를 찾는다(컬럼 설명에 '?' 가 있어도 값이 밀리지 않는다).
 * ============================================================================
 */
