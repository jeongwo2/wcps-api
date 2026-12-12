package com.ruda.wcp.module.support.inquiry.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.apache.ibatis.mapping.MappedStatement;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionTemplate;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.core.io.FileSystemResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import com.ruda.wcp.module.support.inquiry.dto.request.InquirySearchRequest;
import com.ruda.wcp.module.support.inquiry.mapper.InquiryMapper.Action;
import com.ruda.wcp.module.support.inquiry.model.Inquiry;

/** H2 MariaDB 모드에서 실제 SQL·제약·단독 패치·동시 갱신을 검증한다. */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class InquiryMapperTest {
    @Autowired private InquiryMapper mapper;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private SqlSessionFactory factory;
    @Autowired private SqlSessionTemplate session;

    @Test
    void generatedIdAuditOwnershipAndSearchPersist() {
        Inquiry mine = inquiry(1001L, "내 문의");
        mapper.insertInquiry(mine);
        mapper.insertInquiry(inquiry(1002L, "타인 문의"));
        assertThat(mine.getInquiryId()).isPositive();
        Inquiry loaded = mapper.selectInquiry(1001L, mine.getInquiryId());
        assertThat(loaded.getCreatedAt()).isNotNull();
        assertThat(loaded.getUpdatedAt()).isNotNull();
        assertThat(loaded.getCreatedBy()).isEqualTo("test");
        assertThat(loaded.getStatusCode()).isEqualTo("RECEIVED");
        assertThat(mapper.selectInquiry(1002L, mine.getInquiryId())).isNull();
        InquirySearchRequest search = new InquirySearchRequest();
        search.setKeyword("문의");
        assertThat(mapper.countInquiries(1001L, search)).isEqualTo(1L);
        assertThat(mapper.selectInquiries(1001L, search)).extracting(Inquiry::getInquiryId).containsExactly(mine.getInquiryId());
        search.setStatusCode("ANSWERED");
        assertThat(mapper.countInquiries(1001L, search)).isZero();
        assertThat(mapper.selectInquiries(1001L, search)).isEmpty();
    }

    @Test
    void sqlRejectsWrongOwnerStaleVersionAndProcessedStateAndAdvancesWithinSameMillisecond() {
        Inquiry value = inquiry(1001L, "원본");
        mapper.insertInquiry(value);
        LocalDateTime version = mapper.selectInquiry(1001L, value.getInquiryId()).getUpdatedAt();
        value.setTitle("갱신");
        value.setRequesterId(1002L);
        assertThat(mapper.updateInquiry(value, version)).isZero();
        assertThat(mapper.cancelInquiry(1002L, value.getInquiryId(), version, "test")).isZero();
        value.setRequesterId(1001L);
        assertThat(mapper.updateInquiry(value, version)).isEqualTo(1);
        LocalDateTime next = mapper.selectInquiry(1001L, value.getInquiryId()).getUpdatedAt();
        assertThat(next).isAfter(version);
        assertThat(mapper.updateInquiry(value, version)).isZero();
        assertThat(mapper.cancelInquiry(1001L, value.getInquiryId(), version, "test")).isZero();
        jdbc.update("UPDATE tb_inquiry SET status_code='IN_PROGRESS' WHERE inquiry_id=?", value.getInquiryId());
        assertThat(mapper.updateInquiry(value, next)).isZero();
        assertThat(mapper.cancelInquiry(1001L, value.getInquiryId(), next, "test")).isZero();
        assertThat(mapper.selectInquiry(1001L, value.getInquiryId()).getTitle()).isEqualTo("갱신");
    }

    @Test
    void menuPermissionRequiresActiveSameSystemUnexpiredAssignment() {
        jdbc.update("DELETE FROM tb_author_menu WHERE author_grp_id=1 AND menu_id IN"
                + " (SELECT menu_id FROM tb_menu WHERE menu_code='CMN_HELP')");
        assertThat(mapper.selectAuthorizedRequester("admin", Action.READ)).isNull();
        jdbc.update("INSERT INTO tb_author_menu (author_grp_id,menu_id,inquire_yn,create_yn,update_yn,created_by)"
                + " SELECT 1,menu_id,'Y','N','Y','test' FROM tb_menu WHERE menu_code='CMN_HELP' AND sys_id=1");
        session.clearCache(); // JdbcTemplate으로 바꾼 테스트 픽스처는 MyBatis 캐시를 무효화하지 않는다.
        assertThat(mapper.selectAuthorizedRequester("admin", Action.READ)).isEqualTo(1001L);
        assertThat(mapper.selectAuthorizedRequester("admin", Action.CREATE)).isNull();
        assertThat(mapper.selectAuthorizedRequester("admin", Action.UPDATE)).isEqualTo(1001L);
        jdbc.update("UPDATE tb_user_author SET valid_to=DATE '2000-01-01' WHERE user_id=1001 AND author_grp_id=1");
        session.clearCache();
        assertThat(mapper.selectAuthorizedRequester("admin", Action.READ)).isNull();
        jdbc.update("UPDATE tb_user_author SET valid_to=NULL,valid_from=DATE '2999-01-01' WHERE user_id=1001 AND author_grp_id=1");
        session.clearCache();
        assertThat(mapper.selectAuthorizedRequester("admin", Action.READ)).isNull();
        jdbc.update("UPDATE tb_user_author SET valid_from=NULL WHERE user_id=1001 AND author_grp_id=1");
        jdbc.update("UPDATE tb_menu SET use_yn='N' WHERE menu_code='CMN_HELP'");
        session.clearCache();
        assertThat(mapper.selectAuthorizedRequester("admin", Action.READ)).isNull();
        jdbc.update("UPDATE tb_menu SET use_yn='Y' WHERE menu_code='CMN_HELP'");
        jdbc.update("UPDATE tb_author_grp SET use_yn='N' WHERE author_grp_id=1");
        session.clearCache();
        assertThat(mapper.selectAuthorizedRequester("admin", Action.READ)).isNull();
    }

    @Test
    void databaseRejectsInvalidTypeStatusOwnerAndInconsistentAnswer() {
        assertThatThrownBy(() -> mapper.insertInquiry(inquiry(9999999L, "없는 소유자")))
                .isInstanceOf(DataIntegrityViolationException.class);
        Inquiry invalid = inquiry(1001L, "유형");
        invalid.setTypeCode("OTHER");
        assertThatThrownBy(() -> mapper.insertInquiry(invalid)).isInstanceOf(DataIntegrityViolationException.class);
        Inquiry value = inquiry(1001L, "제약");
        mapper.insertInquiry(value);
        assertThatThrownBy(() -> jdbc.update("UPDATE tb_inquiry SET status_code='WAITING' WHERE inquiry_id=?", value.getInquiryId()))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE tb_inquiry SET status_code='ANSWERED' WHERE inquiry_id=?", value.getInquiryId()))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void standalonePatchPreservesExistingRowsAndOnlyOneConcurrentWriteWins() throws Exception {
        String url = "jdbc:h2:mem:inquiry_patch_test;MODE=MariaDB;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        try (Connection connection = DriverManager.getConnection(url, "sa", "")) {
            try (var statement = connection.createStatement()) {
                statement.execute("CREATE TABLE tb_user (user_id BIGINT PRIMARY KEY)");
                statement.execute("INSERT INTO tb_user VALUES (1)");
                statement.execute("CREATE TABLE existing_business_data (id BIGINT PRIMARY KEY, title VARCHAR(50))");
                statement.execute("INSERT INTO existing_business_data VALUES (42,'preserve')");
            }
            ScriptUtils.executeSqlScript(connection,
                    new FileSystemResource(Path.of("..", "database", "h2", "P20261119_create_inquiry_h2.sql")));
            try (var statement = connection.createStatement()) {
                statement.execute("INSERT INTO tb_inquiry (requester_id,type_code,title,body,created_by,updated_by)"
                        + " VALUES (1,'QUESTION','원본','본문','test','test')");
            }
            LocalDateTime version;
            try (var result = connection.createStatement().executeQuery("SELECT updated_at FROM tb_inquiry WHERE inquiry_id=1")) {
                result.next();
                version = result.getObject(1, LocalDateTime.class);
            }
            MappedStatement mapped = factory.getConfiguration()
                    .getMappedStatement(InquiryMapper.class.getName() + ".cancelInquiry");
            Map<String, Object> parameters = Map.of("requesterId", 1L, "inquiryId", 1L, "version", version, "updatedBy", "test");
            CountDownLatch start = new CountDownLatch(1);
            // ExecutorService 의 AutoCloseable 은 Java 19+ 전용 → pom 기준 Java 17 에서도 컴파일되도록 finally 로 종료한다
            ExecutorService executor = Executors.newFixedThreadPool(2);
            try {
                var first = executor.submit(() -> executeCancel(url, mapped, parameters, start));
                var second = executor.submit(() -> executeCancel(url, mapped, parameters, start));
                start.countDown();
                assertThat(first.get(10, TimeUnit.SECONDS) + second.get(10, TimeUnit.SECONDS)).isEqualTo(1);
            } finally {
                executor.shutdownNow();
            }
            try (var result = connection.createStatement().executeQuery("SELECT title FROM existing_business_data WHERE id=42")) {
                assertThat(result.next()).isTrue();
                assertThat(result.getString(1)).isEqualTo("preserve");
            }
            try (var result = connection.createStatement().executeQuery("SELECT status_code,updated_at FROM tb_inquiry WHERE inquiry_id=1")) {
                result.next();
                assertThat(result.getString(1)).isEqualTo("CANCELED");
                assertThat(result.getObject(2, LocalDateTime.class)).isAfter(version);
            }
        } finally {
            try (Connection connection = DriverManager.getConnection(url, "sa", "");
                 var statement = connection.createStatement()) {
                statement.execute("SHUTDOWN");
            }
        }
    }

    @Test
    void mariadbPatchIsTheSameAdditiveDefinitionAsTheCanonicalSchema() throws Exception {
        String canonical = Files.readString(Path.of("..", "database", "migration", "V001__create_tables.sql"));
        String patch = Files.readString(Path.of("..", "database", "script-inputs", "P20261119_create_inquiry_mariadb.sql"));
        assertThat(patch.substring(patch.indexOf("CREATE TABLE tb_inquiry")).replace("\r\n", "\n").trim())
                .isEqualTo(canonical.substring(canonical.indexOf("CREATE TABLE tb_inquiry")).replace("\r\n", "\n").trim());
    }

    private int executeCancel(String url, MappedStatement mapped, Map<String, Object> parameters, CountDownLatch start) throws Exception {
        if (!start.await(5, TimeUnit.SECONDS)) throw new IllegalStateException("동시 실행 대기 시간 초과");
        var boundSql = mapped.getBoundSql(parameters);
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             PreparedStatement statement = connection.prepareStatement(boundSql.getSql())) {
            factory.getConfiguration().newParameterHandler(mapped, parameters, boundSql).setParameters(statement);
            return statement.executeUpdate();
        }
    }

    private Inquiry inquiry(Long owner, String title) {
        Inquiry value = new Inquiry();
        value.setRequesterId(owner);
        value.setTypeCode("QUESTION");
        value.setTitle(title);
        value.setBody("내용");
        value.markCreatedBy("test");
        return value;
    }
}
