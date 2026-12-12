package com.ruda.wcp.module.document.shared.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

/** 실제 H2 Mapper·파일 저장·인증·CSRF·소유권·공유 만료 경계를 함께 검증한다. */
@SpringBootTest(properties = "wcp.documents.storage-path=target/test-documents")
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class SharedDocumentIntegrationTest {
    private static final String BASE = "/api/portal/documents";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;

    private MockMultipartFile file(String name, String text) {
        return new MockMultipartFile("file", name, "text/plain", text.getBytes(StandardCharsets.UTF_8));
    }
    private long upload() throws Exception {
        String response = mvc.perform(multipart(BASE).file(file("document-test.txt", "original"))
                .with(user("admin")).with(csrf())).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("document-test.txt"))
                .andExpect(jsonPath("$.data.storageKey").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(response).path("data").path("id").asLong();
    }
    private String share(long userId, String permission, String expires) {
        return "{\"userId\":" + userId + ",\"permission\":\"" + permission + "\",\"expires\":" + expires + "}";
    }
    @Test
    void completeLifecycleAndSharingBoundaries() throws Exception {
        long id = upload();
        Long target = jdbc.queryForObject("SELECT user_id FROM tb_user WHERE login_id='developer'", Long.class);
        mvc.perform(get(BASE + "/mine").with(user("admin"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("document-test.txt"));
        mvc.perform(get(BASE + "/users").with(user("admin"))).andExpect(status().isOk());
        mvc.perform(post(BASE).with(user("admin")).with(csrf())).andExpect(status().isUnsupportedMediaType());
        mvc.perform(get(BASE + "/{id}/download", id).with(user("developer"))).andExpect(status().isForbidden());
        mvc.perform(delete(BASE + "/{id}", id).with(user("developer")).with(csrf())).andExpect(status().isForbidden());
        mvc.perform(put(BASE + "/{id}/shares", id).with(user("developer")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(share(target, "EDIT", "null")))
                .andExpect(status().isForbidden());

        mvc.perform(put(BASE + "/{id}/shares", id).with(user("admin")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(share(target, "READ", "null")))
                .andExpect(status().isOk());
        mvc.perform(get(BASE + "/shared").with(user("developer"))).andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].permission").value("READ"));
        mvc.perform(get(BASE + "/{id}/download", id).with(user("developer"))).andExpect(status().isOk())
                .andExpect(content().bytes("original".getBytes(StandardCharsets.UTF_8)));
        mvc.perform(multipart(BASE + "/{id}/content", id).file(file("update.txt", "changed"))
                .with(r -> { r.setMethod("PUT"); return r; }).with(user("developer")).with(csrf()))
                .andExpect(status().isForbidden());

        mvc.perform(put(BASE + "/{id}/shares", id).with(user("admin")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(share(target, "EDIT", "null")))
                .andExpect(status().isOk());
        mvc.perform(multipart(BASE + "/{id}/content", id).file(file("update.txt", "changed"))
                .with(r -> { r.setMethod("PUT"); return r; }).with(user("developer")).with(csrf()))
                .andExpect(status().isOk());
        mvc.perform(get(BASE + "/{id}/download", id).with(user("admin"))).andExpect(status().isOk())
                .andExpect(content().bytes("changed".getBytes(StandardCharsets.UTF_8)));
        mvc.perform(put(BASE + "/{id}/shares", id).with(user("admin")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(share(target, "READ", "\"2020-01-01\"")))
                .andExpect(status().isBadRequest());
        jdbc.update("UPDATE tb_doc_share SET expires_on='2020-01-01' WHERE doc_id=?", id);
        mvc.perform(get(BASE + "/shared").with(user("developer"))).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get(BASE + "/{id}/download", id).with(user("developer"))).andExpect(status().isForbidden());
        mvc.perform(delete(BASE + "/{id}/shares/{userId}", id, target).with(user("admin")).with(csrf()))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_doc_share WHERE doc_id=?", Long.class, id)).isZero();
        mvc.perform(delete(BASE + "/{id}", id).with(user("admin")).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(BASE + "/{id}/download", id).with(user("admin"))).andExpect(status().isNotFound());
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void committedReplacementAndDeleteRemoveOldFiles() throws Exception {
        long id = upload();
        try {
            String oldKey = jdbc.queryForObject("SELECT storage_key FROM tb_doc_document WHERE doc_id=?", String.class, id);
            Path oldFile = Path.of("target/test-documents").resolve(oldKey);
            assertThat(Files.exists(oldFile)).isTrue();
            mvc.perform(multipart(BASE + "/{id}/content", id).file(file("update.txt", "replacement"))
                    .with(r -> { r.setMethod("PUT"); return r; }).with(user("admin")).with(csrf()))
                    .andExpect(status().isOk());
            assertThat(Files.exists(oldFile)).isFalse();
            String key = jdbc.queryForObject("SELECT storage_key FROM tb_doc_document WHERE doc_id=?", String.class, id);
            Path newFile = Path.of("target/test-documents").resolve(key);
            assertThat(Files.exists(newFile)).isTrue();
            mvc.perform(delete(BASE + "/{id}", id).with(user("admin")).with(csrf())).andExpect(status().isOk());
            assertThat(Files.exists(newFile)).isFalse();
        } finally {
            mvc.perform(delete(BASE + "/{id}", id).with(user("admin")).with(csrf()));
        }
    }

    @Test
    void authenticationCsrfAndInvalidFileAreRejected() throws Exception {
        mvc.perform(get(BASE + "/mine")).andExpect(status().isUnauthorized());
        mvc.perform(multipart(BASE).file(file("test.txt", "test")).with(user("admin"))).andExpect(status().isForbidden());
        for (String name : new String[]{"../test.txt", "test.exe", "bad\\name.txt", "one\ntwo\nthree.txt"}) {
            mvc.perform(multipart(BASE).file(file(name, "test")).with(user("admin")).with(csrf()))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(multipart(BASE).file(file("fake.pdf", "not a pdf")).with(user("admin")).with(csrf()))
                .andExpect(status().isUnsupportedMediaType());
        mvc.perform(multipart(BASE).file(file("empty.txt", "")).with(user("admin")).with(csrf()))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart(BASE).file(new MockMultipartFile("file", "large.txt", "text/plain", new byte[10485761]))
                .with(user("admin")).with(csrf())).andExpect(status().isBadRequest());
        upload();
        mvc.perform(multipart(BASE).file(file("document-test.txt", "duplicate")).with(user("admin")).with(csrf()))
                .andExpect(status().isConflict());
    }
}

