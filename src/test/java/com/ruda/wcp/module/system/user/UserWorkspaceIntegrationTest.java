package com.ruda.wcp.module.system.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruda.wcp.global.util.SecureRandomUtils;

/** 실제 DB·세션·CSRF로 외부 계정, 실패 잠금, 비밀번호 초기화, 중지와 권한 회수를 검증한다. */
@SpringBootTest @AutoConfigureMockMvc @Transactional
class UserWorkspaceIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper json;
    private static final String BASE = "/api/system/users";
    private String seed() {
        String password = SecureRandomUtils.temporaryPassword(16);
        jdbc.update("INSERT INTO tb_user(user_id,login_id,user_nm,password_hash,external_no,valid_from,valid_to) VALUES(9900201,'workspace.external','외부테스트',?,'WS-EXT-01','2020-01-01','2099-12-31')", encoder.encode(password));
        return password;
    }
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder login(String password) throws Exception {
        return post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsBytes(java.util.Map.of("login_id","workspace.external","password",password)));
    }
    private String version() throws Exception {
        return json.readTree(mvc.perform(get(BASE + "/9900201").with(user("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).at("/data/version").asText();
    }
    private byte[] action(String version) throws Exception { return json.writeValueAsBytes(java.util.Map.of("version",version,"reason","본인 확인 후 처리")); }

    @Test void validatesExternalExpiryAndManagementNumberAndDuplicateLogin() throws Exception {
        seed();
        String input = "{\"loginId\":\"new.external\",\"userNm\":\"외부직원\",\"useYn\":\"Y\",\"authorGrpIds\":[],\"externalNo\":\"WS-NEW-01\"}";
        mvc.perform(post(BASE).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(input)).andExpect(status().isBadRequest());
        String valid = input.substring(0,input.length()-1) + ",\"validTo\":\"2099-12-31\"}";
        mvc.perform(post(BASE).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(valid))
                .andExpect(status().isCreated()).andExpect(header().string("Cache-Control","no-store")).andExpect(jsonPath("$.data.temporaryPassword").isString());
        mvc.perform(post(BASE).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(valid)).andExpect(status().isConflict());
        mvc.perform(get(BASE + "/management-number-availability").with(user("admin")).param("number","WS-EXT-01"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.available").value(false));
    }
    @Test void fifthFailureLocksAccountAndAdministratorUnlocksIt() throws Exception {
        String password = seed();
        for (int attempt=0;attempt<5;attempt++) mvc.perform(login("Invalid-test-password")).andExpect(status().isUnauthorized());
        assertThat(jdbc.queryForObject("SELECT password_err_cnt FROM tb_user WHERE user_id=9900201",Integer.class)).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT lock_yn FROM tb_user WHERE user_id=9900201",String.class)).isEqualTo("Y");
        mvc.perform(login(password)).andExpect(status().isUnauthorized());
        mvc.perform(post(BASE + "/unlock").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"userIds\":[9900201],\"reason\":\"본인 확인\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.successCount").value(1));
        var result = mvc.perform(login(password)).andExpect(status().isOk()).andReturn();
        mvc.perform(get("/api/auth/me").session((MockHttpSession)result.getRequest().getSession(false))).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_sys_log WHERE log_cat_cd='ACCESS' AND user_id=9900201",Long.class)).isGreaterThanOrEqualTo(7);
    }
    @Test void resetReturnsSecretOnceAndRevokesExistingSession() throws Exception {
        String password = seed();
        var logged = mvc.perform(login(password)).andExpect(status().isOk()).andReturn();
        var session = (MockHttpSession)logged.getRequest().getSession(false);
        String body = mvc.perform(post(BASE + "/9900201/reset-password").with(user("admin")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(action(version())))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control","no-store")).andReturn().getResponse().getContentAsString();
        String temporary = json.readTree(body).at("/data/temporaryPassword").asText();
        assertThat(encoder.matches(temporary,jdbc.queryForObject("SELECT password_hash FROM tb_user WHERE user_id=9900201",String.class))).isTrue();
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isForbidden());
        String detail = mvc.perform(get(BASE + "/9900201").with(user("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(detail).doesNotContain(temporary,"passwordHash","temporaryPassword");
        mvc.perform(login(temporary)).andExpect(status().isOk());
    }
    @Test void stoppingAccountRevokesAllRolesAuditsAndBlocksOldSession() throws Exception {
        String password = seed();
        jdbc.update("INSERT INTO tb_user_author(user_id,sys_id,author_grp_id,created_by) SELECT 9900201,sys_id,author_grp_id,'test' FROM tb_author_grp WHERE sys_id=1 LIMIT 1");
        var session = (MockHttpSession)mvc.perform(login(password)).andExpect(status().isOk()).andReturn().getRequest().getSession(false);
        String before = version();
        mvc.perform(post(BASE + "/9900201/disable").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(action(before))).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_user_author WHERE user_id=9900201",Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_user_author_his WHERE user_id=9900201 AND action_code='REVOKE'",Long.class)).isEqualTo(1);
        mvc.perform(get("/api/auth/me").session(session)).andExpect(status().isForbidden());
        mvc.perform(post(BASE + "/9900201/disable").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(action(before))).andExpect(status().isConflict());
    }
    @Test void expiryAndSsoResetAreEnforcedByServer() throws Exception {
        String password = seed();
        jdbc.update("UPDATE tb_user SET valid_to=? WHERE user_id=9900201",LocalDate.now().minusDays(1));
        mvc.perform(login(password)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").with(user("workspace.external"))).andExpect(status().isForbidden());
        jdbc.update("UPDATE tb_user SET valid_to='2099-12-31',auth_type_code='SSO' WHERE user_id=9900201");
        mvc.perform(post(BASE + "/9900201/reset-password").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(action(version()))).andExpect(status().isBadRequest());
    }
    @Test void summarySearchAndSecurityValidationUseActualData() throws Exception {
        seed();
        mvc.perform(get(BASE + "/summary").with(user("admin"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.total").isNumber());
        mvc.perform(get(BASE).with(user("admin")).param("accountType","EXTERNAL").param("keyword","WS-EXT-01"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(1));
        mvc.perform(post(BASE + "/9900201/reset-password").with(user("admin")).contentType(MediaType.APPLICATION_JSON).content(action(version()))).andExpect(status().isForbidden());
        mvc.perform(post(BASE + "/9900201/disable").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"version\":\"2000-01-01T00:00:00\",\"reason\":\" \"}")).andExpect(status().isBadRequest());
        mvc.perform(post(BASE + "/9900201/disable").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(action("2000-01-01T00:00:00"))).andExpect(status().isConflict());
    }
}
