package com.ruda.wcp.module.operation.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.module.operation.integration.service.InterfaceExecutionPort;

/** 실제 SQL과 보안 경계를 검사한다. 테스트 실행기는 외부 시스템을 호출하지 않는다. */
@SpringBootTest @AutoConfigureMockMvc @Transactional @Import(InterfaceIntegrationTest.Adapter.class)
class InterfaceIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    private static final String URL = "/api/operation/interfaces";
    @TestConfiguration static class Adapter {
        @Bean InterfaceExecutionPort gw() { return new InterfaceExecutionPort() {
            public String systemCode() { return "GW"; }
            public void signal(String requestId) { }
            public boolean testConnection() { return true; }
        }; }
    }
    private void seed() {
        jdbc.update("INSERT INTO tb_if_system(system_code,system_name) SELECT 'GW','test GW' WHERE NOT EXISTS(SELECT 1 FROM tb_if_system WHERE system_code='GW')");
        jdbc.update("UPDATE tb_if_system SET enabled_yn='Y' WHERE system_code='GW'");
        jdbc.update("INSERT INTO tb_if_run(run_id,system_code,job_code,job_name,direction,transaction_id,status_code,request_url,request_payload,response_payload,created_by) VALUES(9900001,'GW','IF_TEST','test','IN','test-tx','PARTIAL',?,?,?,'test')",
                "https://secret:password@example.com/api?token=secret", "{\"empNo\":\"PRIVATE-EMPLOYEE\",\"account\":\"123456789\",\"status\":\"APPROVED\"}", "{\"message\":\"secret-token\",\"errorCode\":\"E504\"}");
        jdbc.update("INSERT INTO tb_if_record(record_id,run_id,business_key,status_code,attempts,created_by) VALUES(9900001,9900001,'private-key-1','SUCCESS',0,'test'),(9900002,9900001,'private-key-2','FAILED',0,'test'),(9900003,9900001,'private-key-3','FAILED',3,'test')");
    }
    private String retryBody(String id, String records) { return "{\"requestId\":\"" + id + "\",\"recordIds\":" + records + "}"; }
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder retry(String body) {
        return post(URL + "/retries").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body);
    }
    @Test void protectsAdministrationAndRequiresCsrf() throws Exception {
        mvc.perform(get(URL + "/systems")).andExpect(status().isUnauthorized());
        mvc.perform(get(URL + "/systems").with(user("forged").roles("SYS_ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(post(URL + "/retries").with(user("admin")).contentType(MediaType.APPLICATION_JSON).content(retryBody(UUID.randomUUID().toString(), "[9900002]"))).andExpect(status().isForbidden());
    }
    @Test void exposesOnlyMaskedPayloadAndNeverCredentials() throws Exception {
        seed();
        String result = mvc.perform(get(URL + "/runs/9900001").with(user("admin"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.requestPayload.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.records[0].status").value("FAILED"))
                .andReturn().getResponse().getContentAsString();
        assertThat(result).doesNotContain("PRIVATE-EMPLOYEE", "123456789", "secret-token", "password", "token=", "private-key");
    }
    @Test void queuesOnlyFailedRecordAndReplaysSameRequestWithoutDuplicate() throws Exception {
        seed();
        String id = UUID.randomUUID().toString(), body = retryBody(id, "[9900002]");
        mvc.perform(retry(body)).andExpect(status().isOk()).andExpect(jsonPath("$.data.accepted").value(1)).andExpect(jsonPath("$.data.status").value("REQUESTED"));
        mvc.perform(retry(body)).andExpect(status().isOk());
        mvc.perform(retry(retryBody(UUID.randomUUID().toString(), "[9900002]"))).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_if_command WHERE request_id=?", Long.class, id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT status_code FROM tb_if_record WHERE record_id=9900001", String.class)).isEqualTo("SUCCESS");
        assertThat(jdbc.queryForObject("SELECT status_code FROM tb_if_record WHERE record_id=9900002", String.class)).isEqualTo("RETRY_REQUESTED");
        assertThat(jdbc.queryForObject("SELECT attempts FROM tb_if_record WHERE record_id=9900002", Integer.class)).isEqualTo(1);
    }
    @Test void refusesMixedSuccessSelectionAndAttemptLimitAtomically() throws Exception {
        seed();
        for (String records : new String[]{"[9900001,9900002]", "[9900002,9900003]", "[9900002,9999999]"}) {
            String id = UUID.randomUUID().toString();
            mvc.perform(retry(retryBody(id, records))).andExpect(status().isConflict());
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_if_request WHERE request_id=?", Long.class, id)).isZero();
        }
        assertThat(jdbc.queryForObject("SELECT status_code FROM tb_if_record WHERE record_id=9900002", String.class)).isEqualTo("FAILED");
    }
    @Test void refusesUnconfiguredConnectionsAndDuplicateSync() throws Exception {
        String body = "{\"requestId\":\"" + UUID.randomUUID() + "\"}";
        mvc.perform(post(URL + "/systems/HR/sync").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        seed();
        mvc.perform(post(URL + "/systems/GW/sync").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        mvc.perform(post(URL + "/systems/GW/sync").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"requestId\":\"" + UUID.randomUUID() + "\"}")).andExpect(status().isConflict());
    }
}
