package com.ruda.wcp.module.devportal.catalog.service;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.module.devportal.DevPortalErrorCode;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.ColumnUsage;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.DbColumn;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.DbTable;
import com.ruda.wcp.module.devportal.catalog.dto.CatalogResponses.DbTableDetail;
import com.ruda.wcp.module.devportal.support.service.DeveloperChecker;
import com.ruda.wcp.module.devportal.support.service.DevEnvironment;
import com.ruda.wcp.module.devportal.catalog.dto.DbSpecDtos;
import com.ruda.wcp.module.devportal.doc.mapper.FunctionSpecMapper;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.catalog.service.DbCatalogService
 * 프로그램 목적: 개발자 포털 "DB 명세"(DVP_DB_DOC)를 위해 실제 DB 의 테이블·컬럼·인덱스 정의를 읽어 보여 준다.
 *  - 업무 설명: 문서를 따로 관리하지 않고 DB 메타데이터(JDBC DatabaseMetaData)를 직접 읽으므로 항상 최신이다.
 *               H2(local)와 MariaDB(dev)에서 같은 코드로 동작하며, 테이블·컬럼 설명은 DDL 의 COMMENT 를 사용한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 테이블·컬럼 메타 검색  2) 테이블 상세·DDL·ERD  3) 화면 사용처와 표준 용어의 컬럼 사용처
 * 코딩 순서 : ① 개발자 권한·환경 확인 → ② 연결에서 메타데이터 조회 → ③ 이름 소문자 정규화 → ④ 응답 변환
 *  - 책임      : DB 구조 조회 (읽기 전용, 데이터 행은 읽지 않는다)
 *  - 허용 의존 : global, module.devportal 내부
 *  - 보안      : 운영 환경에서는 꺼 둔다(wcp.devportal.catalog.enabled=false). 테이블명은 영문·숫자·밑줄만 허용한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.28  테이블 검색에서 컬럼명과 일치 구분 제공
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 조회 전용
public class DbCatalogService {

    /** 테이블·컬럼 이름으로 허용하는 형식. 메타데이터 패턴 인젝션과 이상 입력을 막는다. */
    private static final Pattern NAME = Pattern.compile("^[A-Za-z0-9_]{1,64}$");
    private static final String[] TABLE_TYPES = {"TABLE"};

    private final DataSource dataSource;
    private final DeveloperChecker developerChecker;
    private final DevEnvironment environment;
    private final FunctionSpecMapper catalogMapper;

    /** 운영에서는 false. 환경변수 WCP_DEVPORTAL_CATALOG_ENABLED 로 바꾼다. */
    @Value("${wcp.devportal.catalog.enabled:false}")
    private boolean catalogEnabled;

    /**
     * 메소드명 : getTables
     * 하는 일  : 테이블 이름·설명에 키워드가 포함된 테이블 목록과 컬럼 수를 이름순으로 반환한다.
     * @param keyword 검색어(없으면 전체)
     * <pre>[사용처] CatalogController.getTables</pre>
     */
    public List<DbTable> getTables(String keyword) {
        return searchTables(keyword, false).stream()
                .map(row -> new DbTable(row.tableNm(), row.tableComment(), row.columnCnt())).toList();
    }

    /** [2 단계] 선택 환경을 확인한 뒤 검색 범위를 메타데이터로 제한한다. */
    public List<DbSpecDtos.Table> searchTables(String keyword, boolean includeColumn, String requestedEnv) {
        environment.requireCurrent(requestedEnv);
        return searchTables(keyword, includeColumn);
    }

    private List<DbSpecDtos.Table> searchTables(String keyword, boolean includeColumn) {
        requireAccess();
        String input = StringUtils.trimToEmpty(keyword);
        String word = input.toLowerCase(Locale.ROOT);
        String columnWord = includeColumn && !input.isEmpty() ? com.ruda.wcp.global.util.StringUtils.camelToSnake(input) : null;
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData meta = connection.getMetaData();
            ColumnSearch columns = readColumnSearch(meta, connection, columnWord);
            List<DbSpecDtos.Table> tables = new ArrayList<>();
            try (ResultSet rs = meta.getTables(connection.getCatalog(), connection.getSchema(), "%", TABLE_TYPES)) {
                while (rs.next()) {
                    String name = rs.getString("TABLE_NAME").toLowerCase(Locale.ROOT);
                    String comment = StringUtils.defaultString(rs.getString("REMARKS"));
                    DbSpecDtos.Table row = matchTable(name, comment, word, columns);
                    if (row != null) {
                        tables.add(row);
                    }
                }
            }
            tables.sort(java.util.Comparator.comparing(DbSpecDtos.Table::tableNm));
            return tables;
        } catch (SQLException ex) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
    }

    /** 이름·설명 일치가 컬럼 일치보다 먼저 표시된다. */
    private DbSpecDtos.Table matchTable(String name, String comment, String word, ColumnSearch columns) {
        int count = columns.counts().getOrDefault(name, 0);
        if (word.isEmpty()) {
            return new DbSpecDtos.Table(name, comment, count, null, null);
        }
        if (name.contains(word)) {
            return new DbSpecDtos.Table(name, comment, count, DbSpecDtos.MatchKind.TABLE, name);
        }
        if (comment.toLowerCase(Locale.ROOT).contains(word)) {
            return new DbSpecDtos.Table(name, comment, count, DbSpecDtos.MatchKind.KOR, comment);
        }
        String column = columns.matches().get(name);
        return column == null ? null : new DbSpecDtos.Table(name, comment, count, DbSpecDtos.MatchKind.COLUMN, column);
    }

    /**
     * 메소드명 : getTable
     * 하는 일  : 테이블 1개의 컬럼(타입·길이·널 허용·기본키·기본값·설명)과 인덱스를 반환한다.
     * @throws BusinessException DVP_002 없는 테이블, COM_400 이름 형식 오류
     * <pre>[사용처] CatalogController.getTable</pre>
     */
    public DbTableDetail getTable(String tableName) {
        requireAccess();
        String name = requireName(tableName);
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData meta = connection.getMetaData();
            String catalog = connection.getCatalog();
            String schema = connection.getSchema();
            String comment = findTableComment(meta, catalog, schema, name);
            if (comment == null) {
                throw new BusinessException(DevPortalErrorCode.TABLE_NOT_FOUND);
            }
            Set<String> keys = primaryKeys(meta, catalog, schema, name);
            List<DbColumn> columns = new ArrayList<>();
            try (ResultSet rs = meta.getColumns(catalog, schema, escape(meta, name), "%")) {
                while (rs.next()) {
                    String column = rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT);
                    columns.add(new DbColumn(column, rs.getString("TYPE_NAME"), rs.getInt("COLUMN_SIZE"),
                            rs.getInt("NULLABLE") != DatabaseMetaData.columnNoNulls, keys.contains(column),
                            rs.getString("COLUMN_DEF"), StringUtils.defaultString(rs.getString("REMARKS"))));
                }
            }
            return new DbTableDetail(name, comment, columns, indexes(meta, catalog, schema, name));
        } catch (SQLException ex) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * 메소드명 : findColumnUsages
     * 하는 일  : 같은 컬럼명을 가진 테이블 목록(표준 용어의 사용처)을 반환한다.
     * @param columnName 컬럼명(예: user_nm)
     * <pre>[사용처] StandardService.getTermUsages</pre>
     */
    public List<ColumnUsage> findColumnUsages(String columnName) {
        developerChecker.requireDeveloper("DVP_STD_INQ");
        requireCatalogEnabled();
        String target = requireName(columnName);
        List<ColumnUsage> usages = new ArrayList<>();
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData meta = connection.getMetaData();
            try (ResultSet rs = meta.getColumns(connection.getCatalog(), connection.getSchema(), "%", "%")) {
                while (rs.next()) {
                    if (target.equalsIgnoreCase(rs.getString("COLUMN_NAME"))) {
                        usages.add(new ColumnUsage(rs.getString("TABLE_NAME").toLowerCase(Locale.ROOT), target,
                                rs.getString("TYPE_NAME"), rs.getInt("COLUMN_SIZE")));
                    }
                }
            }
        } catch (SQLException ex) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
        usages.sort((left, right) -> left.tableName().compareTo(right.tableName()));
        return usages;
    }

    // ------------------------------------------------------------------------
    // [내부] 메타데이터 조회 보조
    // ------------------------------------------------------------------------

    /** 개발자 권한과 환경 설정(운영에서는 비활성)을 확인한다. */
    private void requireAccess() {
        developerChecker.requireDeveloper("DVP_DB_DOC");
        requireCatalogEnabled();
    }

    private void requireCatalogEnabled() {
        if (!catalogEnabled) {
            throw new BusinessException(DevPortalErrorCode.CATALOG_DISABLED);
        }
    }

    public List<DbSpecDtos.Usage> getUsages(String tableName, boolean writeOnly, String requestedEnv) {
        requireAccess();
        environment.requireCurrent(requestedEnv);
        String name = requireName(tableName);
        try (Connection connection = dataSource.getConnection()) {
            requireTable(connection, name);
            // 기존 문서의 테이블 연결에는 CRUD 구분이 없어 확인된 쓰기 사용처로 분류할 수 없다.
            return writeOnly ? List.of() : catalogMapper.selectTableUsages(name).stream()
                    .map(row -> new DbSpecDtos.Usage(row.getLong("progId"), row.getString("progCode"),
                            row.getString("progNm"), row.getString("progUrl"))).toList();
        } catch (SQLException ex) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
    }

    public DbSpecDtos.Ddl getDdl(String tableName, String requestedEnv) {
        requireAccess();
        environment.requireCurrent(requestedEnv);
        String name = requireName(tableName);
        try (Connection connection = dataSource.getConnection()) {
            requireTable(connection, name);
            if (!"MariaDB".equalsIgnoreCase(connection.getMetaData().getDatabaseProductName())) {
                throw new BusinessException(DevPortalErrorCode.CATALOG_DISABLED);
            }
            // JDBC 식별자는 바인딩할 수 없으므로 형식 검사와 메타데이터 등록 확인을 거친 이름만 사용한다.
            try (Statement statement = connection.createStatement();
                    ResultSet rows = statement.executeQuery("SHOW CREATE TABLE `" + name + "`")) {
                if (!rows.next()) {
                    throw new BusinessException(DevPortalErrorCode.TABLE_NOT_FOUND);
                }
                String ddl = rows.getString(2).replaceAll("(?i)\\s+AUTO_INCREMENT=\\d+", "")
                        .replaceAll("(?i)`[a-z0-9_]+`\\.(?=`)", "");
                if (ddl.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 65_536) {
                    throw new BusinessException(CommonErrorCode.INVALID_INPUT);
                }
                return new DbSpecDtos.Ddl(ddl, "SHOW CREATE TABLE", Instant.now());
            }
        } catch (SQLException ex) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
    }

    /** 실제 외래키만 표시하고 순환 관계와 중복 화살표는 한 번씩만 추가한다. */
    public DbSpecDtos.Erd getErd(String center, int depth, String requestedEnv) {
        requireAccess();
        environment.requireCurrent(requestedEnv);
        String name = requireName(center);
        Set<String> nodes = new java.util.LinkedHashSet<>();
        Set<DbSpecDtos.Edge> edges = new java.util.LinkedHashSet<>();
        Set<String> frontier = Set.of(name);
        nodes.add(name);
        try (Connection connection = dataSource.getConnection()) {
            requireTable(connection, name);
            for (int level = 0; level < depth && !frontier.isEmpty(); level++) {
                Set<String> next = new java.util.LinkedHashSet<>();
                for (String table : frontier) {
                    for (DbSpecDtos.Edge edge : readRelations(connection, table)) {
                        String neighbor = edge.from().equals(table) ? edge.to() : edge.from();
                        if (nodes.contains(neighbor) || nodes.size() < 50) {
                            if (nodes.add(neighbor)) {
                                next.add(neighbor);
                            }
                            edges.add(edge);
                        }
                    }
                }
                frontier = next;
            }
        } catch (SQLException ex) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
        StringBuilder mermaid = new StringBuilder("erDiagram\n");
        nodes.forEach(node -> mermaid.append("    ").append(node).append('\n'));
        edges.forEach(edge -> mermaid.append("    ").append(edge.to()).append(" ||--o{ ")
                .append(edge.from()).append(" : references\n"));
        return new DbSpecDtos.Erd(nodes.stream().map(DbSpecDtos.Node::new).toList(), List.copyOf(edges), mermaid.toString());
    }

    private List<DbSpecDtos.Edge> readRelations(Connection connection, String table) throws SQLException {
        DatabaseMetaData meta = connection.getMetaData();
        String catalog = connection.getCatalog();
        String schema = connection.getSchema();
        var relations = new ArrayList<DbSpecDtos.Edge>();
        try (ResultSet imported = meta.getImportedKeys(catalog, schema, table);
                ResultSet exported = meta.getExportedKeys(catalog, schema, table)) {
            collectRelations(imported, catalog, schema, relations);
            collectRelations(exported, catalog, schema, relations);
        }
        return relations;
    }

    private void collectRelations(ResultSet rows, String catalog, String schema, List<DbSpecDtos.Edge> relations)
            throws SQLException {
        while (rows.next()) {
            if (!StringUtils.equalsIgnoreCase(rows.getString("PKTABLE_CAT"), catalog)
                    || !StringUtils.equalsIgnoreCase(rows.getString("FKTABLE_CAT"), catalog)
                    || !StringUtils.equalsIgnoreCase(rows.getString("PKTABLE_SCHEM"), schema)
                    || !StringUtils.equalsIgnoreCase(rows.getString("FKTABLE_SCHEM"), schema)) {
                continue;
            }
            String from = rows.getString("FKTABLE_NAME").toLowerCase(Locale.ROOT);
            String to = rows.getString("PKTABLE_NAME").toLowerCase(Locale.ROOT);
            if (NAME.matcher(from).matches() && NAME.matcher(to).matches()) {
                relations.add(new DbSpecDtos.Edge(from, to));
            }
        }
    }

    private void requireTable(Connection connection, String name) throws SQLException {
        if (findTableComment(connection.getMetaData(), connection.getCatalog(), connection.getSchema(), name) == null) {
            throw new BusinessException(DevPortalErrorCode.TABLE_NOT_FOUND);
        }
    }

    /**
     * 메소드명 : requireName
     * 하는 일  : 테이블·컬럼 이름이 허용 형식(영문·숫자·밑줄)인지 확인하고 소문자로 정규화한다(메타데이터 조회에 쓰이는 이름 검증).
     * @param value 요청된 이름
     * @return 소문자로 정규화한 이름
     * @throws BusinessException COM_400 형식 오류
     * <pre>
     *  [사용처] DB 명세 조회 메서드
     * </pre>
     */
    private String requireName(String value) {
        if (value == null || !NAME.matcher(value).matches()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return value.toLowerCase(Locale.ROOT);
    }

    /** 메타데이터 패턴에서 _ 와 % 는 와일드카드이므로 이스케이프해 정확히 일치하게 한다. */
    private String escape(DatabaseMetaData meta, String name) throws SQLException {
        String escape = meta.getSearchStringEscape();
        return name.replace("_", escape + "_");
    }

    /** 테이블 설명을 돌려준다. 테이블이 없으면 null(빈 설명은 빈 문자열). */
    private String findTableComment(DatabaseMetaData meta, String catalog, String schema, String name) throws SQLException {
        try (ResultSet rs = meta.getTables(catalog, schema, escape(meta, name), TABLE_TYPES)) {
            while (rs.next()) {
                if (name.equalsIgnoreCase(rs.getString("TABLE_NAME"))) {
                    return StringUtils.defaultString(rs.getString("REMARKS"));
                }
            }
        }
        return null;
    }

    /** 기본키 컬럼 집합. MariaDB 는 원래 이름, H2 는 대문자 이름으로 저장하므로 둘 다 시도한다. */
    private Set<String> primaryKeys(DatabaseMetaData meta, String catalog, String schema, String name) throws SQLException {
        Set<String> keys = new HashSet<>();
        for (String candidate : new String[] {name, name.toUpperCase(Locale.ROOT)}) {
            try (ResultSet rs = meta.getPrimaryKeys(catalog, schema, candidate)) {
                while (rs.next()) {
                    keys.add(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                }
            }
            if (!keys.isEmpty()) {
                break;
            }
        }
        return keys;
    }

    /** 인덱스 이름별로 컬럼을 모아 "이름: 컬럼1, 컬럼2 (UNIQUE)" 형태로 만든다. 기본키 인덱스는 제외한다. */
    private List<String> indexes(DatabaseMetaData meta, String catalog, String schema, String name) throws SQLException {
        Map<String, List<String>> columns = new LinkedHashMap<>();
        Map<String, Boolean> unique = new HashMap<>();
        for (String candidate : new String[] {name, name.toUpperCase(Locale.ROOT)}) {
            try (ResultSet rs = meta.getIndexInfo(catalog, schema, candidate, false, false)) {
                while (rs.next()) {
                    String index = rs.getString("INDEX_NAME");
                    String column = rs.getString("COLUMN_NAME");
                    if (index == null || column == null || index.toUpperCase(Locale.ROOT).startsWith("PRIMARY")
                            || index.toUpperCase(Locale.ROOT).startsWith("PK_") || index.toUpperCase(Locale.ROOT).contains("PRIMARY_KEY")) {
                        continue;
                    }
                    columns.computeIfAbsent(index.toLowerCase(Locale.ROOT), key -> new ArrayList<>()).add(column.toLowerCase(Locale.ROOT));
                    unique.put(index.toLowerCase(Locale.ROOT), !rs.getBoolean("NON_UNIQUE"));
                }
            }
            if (!columns.isEmpty()) {
                break;
            }
        }
        List<String> result = new ArrayList<>();
        columns.forEach((index, cols) -> result.add(index + ": " + String.join(", ", cols) + (unique.get(index) ? " (UNIQUE)" : "")));
        return result;
    }

    /** JDBC 메타데이터를 순회하면서 컬럼 수와 첫 일치 이름을 함께 수집한다. */
    private ColumnSearch readColumnSearch(DatabaseMetaData meta, Connection connection, String columnWord) throws SQLException {
        Map<String, Integer> counts = new HashMap<>();
        Map<String, String> matches = new HashMap<>();
        try (ResultSet rs = meta.getColumns(connection.getCatalog(), connection.getSchema(), "%", "%")) {
            while (rs.next()) {
                String table = rs.getString("TABLE_NAME").toLowerCase(Locale.ROOT);
                counts.merge(table, 1, Integer::sum);
                if (columnWord != null && !matches.containsKey(table)) {
                    String column = rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT);
                    if (column.contains(columnWord)) {
                        matches.put(table, column);
                    }
                }
            }
        }
        return new ColumnSearch(counts, matches);
    }

    private record ColumnSearch(Map<String, Integer> counts, Map<String, String> matches) {
    }
}

/* ============================================================================
 * [코드 리뷰] DB 명세 조회 서비스. 데이터 흐름: Controller → 권한·환경 확인 → JDBC DatabaseMetaData → 이름 소문자 정규화 → 응답 DTO.
 * - 보안 관련: 운영 비활성(설정), 이름 형식 검증과 패턴 이스케이프, 읽기 전용 → SonarQube·ZAP 점검 대상.
 * - 주의: H2 는 이름을 대문자로, MariaDB 는 원래 이름으로 돌려준다. 응답은 항상 소문자로 맞춘다.
 * - ERD는 실제 외래키로 구성한다. 테이블별 Flyway 변경 이력은 승인된 버전 매핑이 필요하다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) DatabaseMetaData: JDBC 가 DB 의 구조(테이블·컬럼·인덱스)를 물어보는 표준 방법이다. 제품별 SQL 이 필요 없다.
 * 2) 패턴 이스케이프: 메타데이터 조회에서 _ 는 "아무 글자 하나"를 뜻한다. 정확한 이름을 찾으려면 이스케이프해야 한다.
 * ============================================================================
 */
