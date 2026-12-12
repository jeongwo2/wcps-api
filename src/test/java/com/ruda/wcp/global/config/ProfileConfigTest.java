package com.ruda.wcp.global.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

class ProfileConfigTest {

    @Nested
    @SpringBootTest
    @DisplayName("local profile (기본값)")
    class LocalProfile {

        @Autowired
        private Environment environment;

        @Autowired
        private JdbcTemplate jdbcTemplate;

        @Test
        @DisplayName("profile 미지정 시 local 이 적용되고 H2 에 접속된다")
        void usesH2ByDefault() {
            assertThat(environment.getActiveProfiles()).isEmpty();
            assertThat(environment.getDefaultProfiles()).containsExactly("local");
            assertThat(environment.getProperty("spring.datasource.url")).startsWith("jdbc:h2:mem:");
            assertThat(jdbcTemplate.queryForObject("SELECT 1", Integer.class)).isEqualTo(1);
        }

        @Test
        @DisplayName("context-path 는 /wcps (Nginx /wcps/api/ 프록시 경로와 일치)")
        void usesWcpsContextPath() {
            assertThat(environment.getProperty("server.servlet.context-path")).isEqualTo("/wcps");
        }
    }

    @Nested
    @SpringBootTest(properties = {
            "WCP_DB_URL=jdbc:mariadb://localhost:3306/wcp",
            "WCP_DB_USERNAME=test",
            "WCP_DB_PASSWORD=test",
            "wcp.startup.db-check=false", // 이 테스트는 설정값만 검증하므로 기동 시 실제 DB 연결 검사는 끈다
            "WCP_API_DOCS_ENABLED=true",
            "WCP_SQL_LOG=true",
            "management.health.db.enabled=false"
    })
    @ActiveProfiles("prod")
    @DisplayName("prod profile")
    class ProdProfile {

        @Autowired
        private Environment environment;

        @Test
        @DisplayName("MariaDB 드라이버를 사용하고, 환경변수와 무관하게 Swagger/SQL 로그가 비활성화된다")
        void usesMariaDbAndDisablesDevFeatures() {
            assertThat(environment.getProperty("spring.datasource.driver-class-name"))
                    .isEqualTo("org.mariadb.jdbc.Driver");
            assertThat(environment.getProperty("spring.sql.init.mode")).isEqualTo("never");
            assertThat(environment.getProperty("springdoc.api-docs.enabled", Boolean.class)).isFalse();
            assertThat(environment.getProperty("springdoc.swagger-ui.enabled", Boolean.class)).isFalse();
            assertThat(environment.getProperty("decorator.datasource.enabled", Boolean.class)).isFalse();
        }
    }
}
