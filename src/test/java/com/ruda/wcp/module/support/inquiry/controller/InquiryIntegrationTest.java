package com.ruda.wcp.module.support.inquiry.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.logging.SqlLoggingInterceptor;

/** 실제 보안 필터·Controller·Service·Mapper·H2를 거치는 본인 문의 계약 검증. 모든 업무 데이터는 롤백한다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class InquiryIntegrationTest {
    private static final String BASE = "/api/support/inquiries";
    private static final String TEXT = "<script>alert('text only')</script>";
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;
    @Autowired private JdbcTemplate jdbc;

    @BeforeEach
    void grantHelpPermissionsInTestOnly() {
        jdbc.update("DELETE FROM tb_author_menu WHERE menu_id IN (SELECT menu_id FROM tb_menu WHERE menu_code='CMN_HELP')"
                + " AND author_grp_id IN (1,4)");
        for (long group : new long[] {1, 4}) {
            jdbc.update("INSERT INTO tb_author_menu (author_grp_id,menu_id,inquire_yn,create_yn,update_yn,created_by)"
                    + " SELECT ?,menu_id,'Y','Y','Y','test' FROM tb_menu WHERE menu_code='CMN_HELP' AND sys_id=1", group);
        }
    }

    @Test
    void authenticationAndCsrfRemainRequiredForEveryWrite() throws Exception {
        mvc.perform(get(BASE)).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE + "/1")).andExpect(status().isUnauthorized());
        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
                post(BASE), put(BASE + "/1"), patch(BASE + "/1/cancel")}) {
            mvc.perform(request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isUnauthorized());
        }
        for (MockHttpServletRequestBuilder request : new MockHttpServletRequestBuilder[] {
                post(BASE), put(BASE + "/1"), patch(BASE + "/1/cancel")}) {
            mvc.perform(request.with(user("admin")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(post(BASE).with(user("admin")).with(csrf().useInvalidToken())
                .contentType(MediaType.APPLICATION_JSON).content(input("제목")))
                .andExpect(status().isForbidden());
    }

    @Test
    void createReturnsSaveResponseAndKeepsServerOwnedFieldsOutOfInput() throws Exception {
        String input = json.writeValueAsString(Map.of("typeCode", "ERROR", "title", "  문의  ", "body", "  " + TEXT + "  ",
                "relatedScreenCode", "CMN_HELP", "requesterId", 1002, "statusCode", "ANSWERED", "answerBody", "위조"));
        JsonNode saved = save(post(BASE), "admin", input, 201);
        assertThat(saved.path("id").asLong()).isPositive();
        assertThat(saved.path("version").asText()).isNotBlank();
        assertThat(saved.size()).isEqualTo(2);
        long id = saved.path("id").asLong();
        mvc.perform(get(BASE + "/{id}", id).with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.inquiryId").value(id))
                .andExpect(jsonPath("$.data.typeCode").value("ERROR"))
                .andExpect(jsonPath("$.data.title").value("문의"))
                .andExpect(jsonPath("$.data.body").value(TEXT))
                .andExpect(jsonPath("$.data.relatedScreenCode").value("CMN_HELP"))
                .andExpect(jsonPath("$.data.statusCode").value("RECEIVED"))
                .andExpect(jsonPath("$.data.answer").isEmpty())
                .andExpect(jsonPath("$.data.version").value(saved.path("version").asText()))
                .andExpect(jsonPath("$.data.requesterId").doesNotExist())
                .andExpect(jsonPath("$.data.answeredBy").doesNotExist());
        Map<String, Object> row = jdbc.queryForMap("SELECT requester_id,created_by,updated_by,created_at,updated_at"
                + " FROM tb_inquiry WHERE inquiry_id=?", id);
        assertThat(((Number) row.get("requester_id")).longValue()).isEqualTo(1001L);
        assertThat(row.get("created_by")).isEqualTo("admin");
        assertThat(row.get("updated_by")).isEqualTo("admin");
        assertThat(row.get("created_at")).isNotNull();
        assertThat(row.get("updated_at")).isNotNull();
    }

    @Test
    void administratorsAlsoSeeOnlyTheirOwnListAndDetailAndCannotChangeOthers() throws Exception {
        JsonNode mine = save(post(BASE), "admin", input("공통검색 내 문의"), 201);
        JsonNode other = save(post(BASE), "general", input("공통검색 타인 문의"), 201);
        long otherId = other.path("id").asLong();
        mvc.perform(get(BASE).with(user("general")).param("keyword", "공통검색"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.content[0].inquiryId").value(otherId));
        mvc.perform(get(BASE + "/{id}", otherId).with(user("general"))).andExpect(status().isOk());
        mvc.perform(get(BASE + "/{id}", mine.path("id").asLong()).with(user("general")))
                .andExpect(status().isNotFound());
        mvc.perform(get(BASE).with(user("admin")).param("keyword", " 공통검색 ").param("requesterId", "1002"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.content[0].inquiryId").value(mine.path("id").asLong()))
                .andExpect(jsonPath("$.data.content[0].body").doesNotExist());
        mvc.perform(get(BASE + "/{id}", otherId).with(user("admin")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("COM_404"));
        mvc.perform(put(BASE + "/{id}", otherId).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(updateInput(other, "타인 수정")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("COM_404"));
        mvc.perform(patch(BASE + "/{id}/cancel", otherId).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(versionInput(other))).andExpect(status().isNotFound());
        mvc.perform(get(BASE + "/9223372036854775807").with(user("admin"))).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT title FROM tb_inquiry WHERE inquiry_id=?", String.class, otherId))
                .isEqualTo("공통검색 타인 문의");
    }

    @Test
    void permissionsAreCheckedPerActionWithoutAdministratorBypass() throws Exception {
        JsonNode value = save(post(BASE), "admin", input("권한 시험"), 201);
        long id = value.path("id").asLong();
        setPermissions("N", "Y", "N");
        mvc.perform(get(BASE).with(user("admin"))).andExpect(status().isForbidden());
        mvc.perform(get(BASE + "/{id}", id).with(user("admin"))).andExpect(status().isForbidden());
        save(post(BASE), "admin", input("등록만 허용"), 201);
        mvc.perform(put(BASE + "/{id}", id).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(updateInput(value, "수정 금지"))).andExpect(status().isForbidden());
        mvc.perform(patch(BASE + "/{id}/cancel", id).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(versionInput(value))).andExpect(status().isForbidden());
        setPermissions("Y", "N", "Y");
        mvc.perform(get(BASE).with(user("admin"))).andExpect(status().isOk());
        save(post(BASE), "admin", input("등록 금지"), 403);
        save(put(BASE + "/{id}", id), "admin", updateInput(value, "수정 허용"), 200);
    }

    @Test
    void searchFiltersAndPagingUseTheSameOwnershipScope() throws Exception {
        save(post(BASE), "admin", input("페이지 공통 1"), 201);
        JsonNode canceled = save(post(BASE), "admin", input("페이지 공통 2"), 201);
        save(patch(BASE + "/{id}/cancel", canceled.path("id").asLong()), "admin", versionInput(canceled), 200);
        JsonNode latest = save(post(BASE), "admin", input("페이지 공통 3"), 201);
        save(post(BASE), "developer", input("페이지 공통 타인"), 201);
        mvc.perform(get(BASE).with(user("admin")).param("keyword", "페이지 공통").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(3))
                .andExpect(jsonPath("$.data.totalPages").value(3)).andExpect(jsonPath("$.data.page").value(1))
                .andExpect(jsonPath("$.data.size").value(1))
                .andExpect(jsonPath("$.data.content[0].inquiryId").value(latest.path("id").asLong()));
        mvc.perform(get(BASE).with(user("admin")).param("keyword", "페이지 공통").param("statusCode", "CANCELED")
                .param("typeCode", "QUESTION"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.content[0].inquiryId").value(canceled.path("id").asLong()));
        mvc.perform(get(BASE).with(user("admin")).param("keyword", "페이지 공통").param("typeCode", "ERROR"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(0))
                .andExpect(jsonPath("$.data.totalPages").value(0)).andExpect(jsonPath("$.data.content").isEmpty());
        mvc.perform(get(BASE).with(user("admin")).param("keyword", "페이지 공통").param("page", "100000")
                .param("statusCode", "").param("typeCode", ""))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(3))
                .andExpect(jsonPath("$.data.content").isEmpty());
    }

    @Test
    void updateAndCancelAdvanceVersionAndRejectStaleRequestsWithoutDeleting() throws Exception {
        JsonNode original = save(post(BASE), "admin", input("최초"), 201);
        long id = original.path("id").asLong();
        JsonNode changed = save(put(BASE + "/{id}", id), "admin", updateInput(original, "변경"), 200);
        assertThat(changed.path("version").asText()).isNotEqualTo(original.path("version").asText());
        mvc.perform(put(BASE + "/{id}", id).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(updateInput(original, "유실 수정")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INQ_002"));
        mvc.perform(patch(BASE + "/{id}/cancel", id).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(versionInput(original))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INQ_002"));
        JsonNode canceled = save(patch(BASE + "/{id}/cancel", id), "admin", versionInput(changed), 200);
        assertThat(canceled.path("version").asText()).isNotEqualTo(changed.path("version").asText());
        mvc.perform(get(BASE + "/{id}", id).with(user("admin")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.statusCode").value("CANCELED"))
                .andExpect(jsonPath("$.data.title").value("변경"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_inquiry WHERE inquiry_id=?", Long.class, id)).isEqualTo(1);
        mvc.perform(patch(BASE + "/{id}/cancel", id).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(versionInput(canceled))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INQ_001"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"IN_PROGRESS", "ANSWERED", "CANCELED"})
    void processedStatesCannotBeUpdatedOrCanceled(String state) throws Exception {
        JsonNode value = save(post(BASE), "admin", input("처리 상태"), 201);
        long id = value.path("id").asLong();
        if ("ANSWERED".equals(state)) {
            jdbc.update("UPDATE tb_inquiry SET status_code=?,answer_body=?,answered_at=CURRENT_TIMESTAMP(3),answered_by='operator',"
                    + "updated_at=TIMESTAMPADD(MICROSECOND,1000,updated_at),updated_by='operator' WHERE inquiry_id=?", state, TEXT, id);
            mvc.perform(get(BASE + "/{id}", id).with(user("admin"))).andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.answer.body").value(TEXT)).andExpect(jsonPath("$.data.answer.answeredAt").isNotEmpty())
                    .andExpect(jsonPath("$.data.answer.answeredBy").doesNotExist());
        } else {
            jdbc.update("UPDATE tb_inquiry SET status_code=? WHERE inquiry_id=?", state, id);
        }
        mvc.perform(put(BASE + "/{id}", id).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(updateInput(value, "금지"))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INQ_001"));
        mvc.perform(patch(BASE + "/{id}/cancel", id).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(versionInput(value))).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INQ_001"));
    }

    @Test
    void invalidInputsAreRejectedBeforePersistence() throws Exception {
        for (Map<String, Object> invalid : java.util.List.of(
                Map.<String, Object>of("typeCode", "OTHER", "title", "제목", "body", "내용"),
                Map.<String, Object>of("typeCode", "QUESTION", "title", " \t ", "body", "내용"),
                Map.<String, Object>of("typeCode", "QUESTION", "title", "제목", "body", " \n "),
                Map.<String, Object>of("typeCode", "QUESTION", "title", "x".repeat(101), "body", "내용"),
                Map.<String, Object>of("typeCode", "QUESTION", "title", "제목", "body", "x".repeat(2001)),
                Map.<String, Object>of("typeCode", "QUESTION", "title", "제목", "body", "내용", "relatedScreenCode", "UNKNOWN_SCREEN"),
                Map.<String, Object>of("typeCode", "QUESTION", "title", "제목", "body", "내용", "relatedScreenCode", "https://invalid"),
                Map.<String, Object>of("typeCode", "QUESTION", "title", "제목", "body", "내용", "relatedScreenCode", "X".repeat(21)))) {
            save(post(BASE), "admin", json.writeValueAsString(invalid), 400);
        }
        for (String[] invalid : new String[][] {
                {"page", "0"}, {"page", "100001"}, {"size", "101"}, {"size", "0"}, {"page", "x"},
                {"statusCode", "WAITING"}, {"typeCode", "OTHER"}, {"keyword", "x".repeat(101)}}) {
            mvc.perform(get(BASE).with(user("admin")).param(invalid[0], invalid[1])).andExpect(status().isBadRequest());
        }
        mvc.perform(get(BASE + "/0").with(user("admin"))).andExpect(status().isBadRequest());
        mvc.perform(get(BASE + "/not-a-number").with(user("admin"))).andExpect(status().isBadRequest());
        for (String invalid : new String[] {"{}", "{\"version\":\"wrong\"}", "{\"version\":\"2026-02-30T12:00:00\"}"}) {
            mvc.perform(patch(BASE + "/1/cancel").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                    .content(invalid)).andExpect(status().isBadRequest());
        }
        save(put(BASE + "/1"), "admin", input("버전 누락"), 400);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_inquiry", Long.class)).isZero();
    }

    @Test
    void confidentialRequestTextDoesNotAppearInBoundSqlLogs() throws Exception {
        Logger logger = (Logger) LoggerFactory.getLogger(SqlLoggingInterceptor.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        try {
            JsonNode value = save(post(BASE), "admin", input("confidential-inquiry-token"), 201);
            save(put(BASE + "/{id}", value.path("id").asLong()), "admin", updateInput(value, "confidential-inquiry-token-updated"), 200);
            mvc.perform(get(BASE).with(user("admin")).param("keyword", "confidential-inquiry-token")).andExpect(status().isOk());
            assertThat(appender.list).noneMatch(event -> event.getFormattedMessage().contains(TEXT)
                    || event.getFormattedMessage().contains("confidential-inquiry-token"));
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    private JsonNode save(MockHttpServletRequestBuilder request, String actor, String body, int expectedStatus) throws Exception {
        String response = mvc.perform(request.with(user(actor)).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus)).andReturn().getResponse().getContentAsString();
        return json.readTree(response).path("data");
    }

    private String input(String title) throws Exception {
        return json.writeValueAsString(Map.of("typeCode", "QUESTION", "title", title, "body", TEXT));
    }

    private String updateInput(JsonNode saved, String title) throws Exception {
        return json.writeValueAsString(Map.of("typeCode", "IMPROVEMENT", "title", title, "body", TEXT,
                "version", saved.path("version").asText()));
    }

    private String versionInput(JsonNode saved) throws Exception {
        return json.writeValueAsString(Map.of("version", saved.path("version").asText()));
    }

    private void setPermissions(String read, String create, String update) {
        jdbc.update("UPDATE tb_author_menu SET inquire_yn=?,create_yn=?,update_yn=? WHERE author_grp_id=1"
                + " AND menu_id IN (SELECT menu_id FROM tb_menu WHERE menu_code='CMN_HELP')", read, create, update);
    }
}
