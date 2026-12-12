package com.ruda.wcp.module.auth;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.util.SecureRandomUtils;
import jakarta.servlet.http.Cookie;

@SpringBootTest(properties = "decorator.datasource.enabled=false")
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class AuthIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private PasswordEncoder encoder;

    @Test
    void rememberMeUsesAnEightHourHttpOnlySessionCookie() throws Exception {
        String password = SecureRandomUtils.urlSafeToken(24);
        jdbc.update("UPDATE tb_user SET password_hash = ? WHERE login_id = ?", encoder.encode(password), "developer");
        Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");

        MvcResult result = mvc.perform(post("/api/auth/login").cookie(token)
                .header("X-XSRF-TOKEN", token.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"login_id\":\"developer\",\"password\":\"" + password + "\",\"remember_me\":true}"))
                .andExpect(status().isOk())
                .andReturn();

        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertThat(session).isNotNull();
        assertThat(session.getMaxInactiveInterval()).isEqualTo(8 * 60 * 60);
        List<String> sessionCookies = result.getResponse().getHeaders(HttpHeaders.SET_COOKIE).stream()
                .filter(cookie -> cookie.startsWith("JSESSIONID="))
                .toList();
        assertThat(sessionCookies).singleElement().satisfies(cookie ->
                assertThat(cookie).contains("Max-Age=28800", "HttpOnly", "SameSite=Lax"));
    }

    @Test
    void administratorCanLogInAndReceiveAuthorizedMenus() throws Exception {
        assertThat(jdbc.queryForList(
                "SELECT menu_code FROM tb_menu WHERE parent_menu_id IS NULL ORDER BY sort_ordr, menu_id",
                String.class))
                .containsExactly("MYW", "UAM", "APR", "CMN", "DOC", "CDV_ORG", "UOM", "AMM", "CIM", "CSM", "OAM");
        assertThat(jdbc.queryForList(
                "SELECT m.menu_code FROM tb_author_menu am JOIN tb_menu m ON m.menu_id = am.menu_id WHERE am.author_grp_id = 1",
                String.class))
                .doesNotContain("UOM_EMP_MGT", "OAM_LOG_IF", "APR_CFG", "CSM_APPR_CFG",
                        "APR_LINE_MGT", "CMN_HELP", "UOM_EMP_POP", "UAM_USER_POP", "CSM_APPR_POP");
        String password = SecureRandomUtils.urlSafeToken(24);
        jdbc.update("UPDATE tb_user SET password_hash = ? WHERE login_id = ?", encoder.encode(password), "developer");
        jdbc.update("UPDATE tb_menu SET menu_type_code = 'PAGE' WHERE menu_code = 'UAM_USER_HIST' AND sys_id = 1");
        Cookie token = mvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk()).andReturn().getResponse().getCookie("XSRF-TOKEN");
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"login_id\":\"developer\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isForbidden());

        MvcResult result = mvc.perform(post("/api/auth/login").cookie(token)
                .header("X-XSRF-TOKEN", token.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"login_id\":\"developer\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.roles[0]").value("SYS_ADMIN"))
                .andExpect(jsonPath("$.data.permissions[0]").value("DASHBOARD"))
                .andExpect(jsonPath("$.data.permissions", hasItem("UAM_USER_MGT")))
                .andExpect(jsonPath("$.data.permissions", hasItem("UAM_USER_HIST")))
                .andExpect(jsonPath("$.data.permissions", not(hasItem("UOM_EMP_MGT"))))
                .andExpect(jsonPath("$.data.permissions", not(hasItem("USER_MGT"))))
                .andExpect(jsonPath("$.data.menu_items[0].code").value("MYW"))
                .andExpect(jsonPath("$.data.menu_items[0].name").value("나의 업무"))
                .andExpect(jsonPath("$.data.redirect_path").value("/"))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        mvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.login_id").value("developer"))
                .andExpect(jsonPath("$.data.permissions[0]").value("DASHBOARD"))
                .andExpect(jsonPath("$.data.menu_items[0].code").value("MYW"))
                .andExpect(jsonPath("$.data.menu_items[0].name").value("나의 업무"));
        mvc.perform(get("/api/system/users").session(session)).andExpect(status().isOk());
        Cookie rotated = result.getResponse().getCookie("XSRF-TOKEN");
        mvc.perform(post("/api/auth/logout").session(session).cookie(rotated)
                .header("X-XSRF-TOKEN", rotated.getValue())).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidPasswordDoesNotCreateSession() throws Exception {
        Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        mvc.perform(post("/api/auth/login").cookie(token).header("X-XSRF-TOKEN", token.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"login_id\":\"developer\",\"password\":\"" + SecureRandomUtils.urlSafeToken(24) + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_001"));
    }

    @Test
    void expiredOrDisabledManagerAssignmentDoesNotGrantDashboard() throws Exception {
        String password = SecureRandomUtils.urlSafeToken(24);
        jdbc.update("UPDATE tb_user SET password_hash = ? WHERE login_id = ?", encoder.encode(password), "developer");
        jdbc.update("UPDATE tb_user_author SET valid_to = DATE '2000-01-01' WHERE user_id = 1002");
        Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        mvc.perform(post("/api/auth/login").cookie(token).header("X-XSRF-TOKEN", token.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"login_id\":\"developer\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions").isEmpty())
                .andExpect(jsonPath("$.data.menu_items").isEmpty());
    }

    @Test
    void localGeneralUserCanAccessOnlyTheLimitedDashboard() throws Exception {
        String password = SecureRandomUtils.urlSafeToken(24);
        jdbc.update("UPDATE tb_user SET auth_type_code = 'LOCAL', password_hash = ? WHERE login_id = ?",
                encoder.encode(password), "general");
        Cookie token = mvc.perform(get("/api/auth/csrf")).andReturn().getResponse().getCookie("XSRF-TOKEN");
        MvcResult result = mvc.perform(post("/api/auth/login").cookie(token)
                .header("X-XSRF-TOKEN", token.getValue())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"login_id\":\"general\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissions[0]").value("DASHBOARD"))
                .andExpect(jsonPath("$.data.roles[0]").value("GEN_USER"))
                .andExpect(jsonPath("$.data.permissions", org.hamcrest.Matchers.hasSize(1)))
                .andExpect(jsonPath("$.data.menu_items").isEmpty())
                .andReturn();
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        mvc.perform(get("/api/system/users").session(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/system/users").session(session)).andExpect(status().isForbidden());
    }
}
