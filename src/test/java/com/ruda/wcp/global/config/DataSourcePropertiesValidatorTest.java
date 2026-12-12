package com.ruda.wcp.global.config;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class DataSourcePropertiesValidatorTest {

    @Test
    @DisplayName("DB 접속 정보가 모두 있으면 통과한다")
    void passesWhenAllPresent() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:mariadb://db:3306/wcp")
                .withProperty("spring.datasource.username", "wcp_app")
                .withProperty("spring.datasource.password", "secret");

        assertThatCode(() -> new DataSourcePropertiesValidator(env).afterPropertiesSet())
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("환경변수 미설정(placeholder 미해석)·빈 값이면 기동을 중단하고, 메시지에 값은 노출하지 않는다")
    void failsWhenMissing() {
        MockEnvironment env = new MockEnvironment()
                .withProperty("spring.datasource.url", "${WCP_DB_URL}")
                .withProperty("spring.datasource.username", "wcp_app")
                .withProperty("spring.datasource.password", "");

        assertThatThrownBy(() -> new DataSourcePropertiesValidator(env).afterPropertiesSet())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("spring.datasource.url")
                .hasMessageContaining("spring.datasource.password")
                .hasMessageNotContaining("spring.datasource.username")
                .hasMessageNotContaining("wcp_app");
    }
}
