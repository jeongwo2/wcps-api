package com.ruda.wcp.module.document.shared.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** 명시적으로 요청한 경우에만 개발 MariaDB를 검증한다. DB·파일 변경은 테스트 종료 시 롤백한다. */
@SpringBootTest(properties = "wcp.documents.storage-path=target/dev-document-test")
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@EnabledIfEnvironmentVariable(named = "WCP_DEV_DOCUMENT_SMOKE", matches = "true")
@Transactional
class SharedDocumentDevIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @Test void mariaDbDocumentRoundtrip() throws Exception {
        String actor = jdbc.queryForObject("SELECT login_id FROM tb_user WHERE use_yn='Y' AND status_code='ACTIVE' ORDER BY user_id LIMIT 1", String.class);
        String name = "wcps-check-" + UUID.randomUUID() + ".txt";
        String result = mvc.perform(multipart("/api/portal/documents")
                .file(new MockMultipartFile("file", name, "text/plain", "dev-roundtrip".getBytes(StandardCharsets.UTF_8)))
                .with(user(actor)).with(csrf())).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(result).path("data").path("id").asLong();
        mvc.perform(get("/api/portal/documents/mine").with(user(actor))).andExpect(status().isOk());
        mvc.perform(get("/api/portal/documents/shared").with(user(actor))).andExpect(status().isOk());
        mvc.perform(get("/api/portal/documents/users").with(user(actor))).andExpect(status().isOk());
        mvc.perform(get("/api/portal/documents/{id}/download", id).with(user(actor)))
                .andExpect(status().isOk()).andExpect(content().bytes("dev-roundtrip".getBytes(StandardCharsets.UTF_8)));
        mvc.perform(delete("/api/portal/documents/{id}", id).with(user(actor)).with(csrf())).andExpect(status().isOk());
    }
}

