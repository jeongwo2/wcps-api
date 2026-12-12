package com.ruda.wcp.module.operation.log;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** 실제 인가·H2 SQL·CSRF·낙관적 잠금·원본 스택 비노출을 함께 검사한다. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class OpsStatusIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    private void seed() {
        jdbc.update("INSERT INTO tb_sys_log(log_seq,sys_id,log_cat_cd,log_type_code,error_code,trace_id,req_url,http_method,http_status,process_status_code,log_cntnt) VALUES(9900001,1,'ERR','ERROR','COM_500','ops-test','/api/example?token=secret','POST',500,'OPEN',?)",
                "password=secret\n at com.ruda.wcp.Test.run(Test.java:42)\n at external.Secret.send(token=value)");
    }

    @Test void requiresServerAdministrator() throws Exception {
        mvc.perform(get("/api/operation/status")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/operation/status").with(user("unknown-operator").roles("SYS_ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/operation/error-logs/9900001").with(user("unknown-operator"))).andExpect(status().isForbidden());
    }

    @Test void snapshotAndDetailsHaveSafeMeasuredData() throws Exception {
        seed();
        mvc.perform(get("/api/operation/status").with(user("admin")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.kpi.errors").isNumber())
                .andExpect(jsonPath("$.data.kpi.concurrentUsers").isEmpty()).andExpect(jsonPath("$.data.hourly").isArray());
        String result = mvc.perform(get("/api/operation/error-logs/9900001").with(user("admin")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.version").value(0))
                .andExpect(jsonPath("$.data.retryAllowed").value(false)).andReturn().getResponse().getContentAsString();
        assertThat(result).contains("Test.java:42").doesNotContain("password=", "token=", "external.Secret");
    }

    @Test void savesMemoAndAuditOnceAndRejectsStaleVersion() throws Exception {
        seed();
        String body = "{\"status\":\"IGNORED\",\"memo\":\"중복 경보 확인\",\"version\":0}";
        mvc.perform(patch("/api/operation/error-logs/9900001/action").with(user("admin"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        mvc.perform(patch("/api/operation/error-logs/9900001/action").with(user("admin")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(1)).andExpect(jsonPath("$.data.status").value("IGNORED"));
        mvc.perform(patch("/api/operation/error-logs/9900001/action").with(user("admin")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_sys_log WHERE log_cat_cd='AUDIT' AND parent_log_seq=9900001", Long.class)).isEqualTo(1);
    }

    @Test void validatesReasonStatusAndErrorType() throws Exception {
        seed();
        for (String body : new String[]{"{\"status\":\"CLOSED\",\"memo\":\" \",\"version\":0}",
                "{\"status\":\"INVALID\",\"memo\":\"x\",\"version\":0}",
                "{\"status\":\"OPEN\",\"memo\":\"x\",\"version\":-1}"}) {
            mvc.perform(patch("/api/operation/error-logs/9900001/action").with(user("admin")).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        }
        mvc.perform(get("/api/operation/error-logs/9900099").with(user("admin"))).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT action_version FROM tb_sys_log WHERE log_seq=9900001", Long.class)).isZero();
    }

    @Test
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    void auditFailureRollsBackTheStatusChange() throws Exception {
        seed();
        try {
        jdbc.update("INSERT INTO tb_sys_log(sys_id,log_cat_cd,log_type_code,parent_log_seq,process_status_code,process_memo,action_version,created_by) VALUES(1,'AUDIT','ACTION',9900001,'OPEN','기존 이력',1,'admin')");
        mvc.perform(patch("/api/operation/error-logs/9900001/action").with(user("admin")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CLOSED\",\"memo\":\"완료\",\"version\":0}"))
                .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT action_version FROM tb_sys_log WHERE log_seq=9900001", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT process_status_code FROM tb_sys_log WHERE log_seq=9900001", String.class)).isEqualTo("OPEN");
        } finally {
            jdbc.update("DELETE FROM tb_sys_log WHERE parent_log_seq=9900001");
            jdbc.update("DELETE FROM tb_sys_log WHERE log_seq=9900001");
        }
    }
}
