package com.ruda.wcp.module.system.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** H2 실제 Mapper·Service·Security 경계를 통과하는 인사 기준 API 계약 테스트. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PositionIntegrationTest {
    private static final String URL = "/api/hr/position";
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;

    /** 직무(JB) 형식의 새 기준 코드(JB + 숫자 5자리). 기본 데이터(JB00001~10)와 겹치지 않게 9만번대 난수를 쓴다. */
    private static String newCode() {
        return "JB" + (90000 + java.util.concurrent.ThreadLocalRandom.current().nextInt(10000));
    }

    private String body(String code, String name) {
        return """
                {"type":"JOB","code":"%s","name":"%s","name_en":"TEST",
                 "parent_id":null,"sort_order":10,"use_yn":"Y","valid_from":"2026-01-01",
                 "valid_to":null,"system_codes":["WCP"],"remark":"","change_reason":"통합 테스트"}
                """.formatted(code, name);
    }

    private JsonNode create(String code, String name) throws Exception {
        return json.readTree(mvc.perform(post(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(body(code, name))).andExpect(status().isCreated()).andReturn()
                .getResponse().getContentAsString()).path("data");
    }

    @Test
    void requiresAuthentication() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "operator")
    void requiresAdministrator() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin")
    void validatesSnakeCaseFiltersAndCsrf() throws Exception {
        mvc.perform(get(URL).param("type", "invalid")).andExpect(status().isBadRequest());
        mvc.perform(get(URL).param("use_yn", "X")).andExpect(status().isBadRequest());
        mvc.perform(get(URL).param("base_date", "2026-02-30")).andExpect(status().isBadRequest());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(body("TEST", "테스트")))
                .andExpect(status().isForbidden());
        mvc.perform(get(URL).param("type", "GRADE").param("use_yn", "Y").param("system_code", "WCP")
                .param("base_date", "2026-11-13").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].type").value("GRADE"))
                .andExpect(jsonPath("$.data.content[0].system_codes").isArray());
    }

    @Test
    @WithMockUser(username = "admin")
    void crudPersistsCommonCodeAndHistoryAndDetectsConflicts() throws Exception {
        String code = newCode();
        JsonNode created = create(code, "통합 기준 " + code);
        long id = created.path("id").asLong(), version = created.path("version").asLong();
        assertThat(id).isPositive();
        assertThat(jdbc.queryForObject("SELECT code_val FROM tb_cmmn_code WHERE cmmn_code_id = ?", String.class, id)).isEqualTo(code);
        mvc.perform(get(URL + "/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.data.code").value(code));
        String update = body(code, "수정 " + code).replace("\"type\":\"JOB\",", "")
                .replace("\"change_reason\":\"통합 테스트\"", "\"change_reason\":\"수정 테스트\",\"version\":" + version);
        mvc.perform(put(URL + "/" + id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.version").value(version + 1));
        mvc.perform(put(URL + "/" + id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(update))
                .andExpect(status().isConflict());
        mvc.perform(get(URL + "/" + id + "/histories").param("from_date", "2020-01-01").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(2))
                .andExpect(jsonPath("$.data.content[0].after.name").value("수정 " + code));
        mvc.perform(get(URL + "/export").param("code", code)).andExpect(status().isOk())
                .andExpect(content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        mvc.perform(delete(URL + "/" + id).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"change_reason\":\"삭제 테스트\",\"version\":" + (version + 1) + "}"))
                .andExpect(status().isOk());
        mvc.perform(get(URL + "/" + id)).andExpect(status().isNotFound());
        mvc.perform(get(URL + "/" + id + "/histories")).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCount").value(3))
                .andExpect(jsonPath("$.data.content[0].action").value("DELETE"));
    }

    @Test
    @WithMockUser(username = "admin")
    void rejectsDuplicateNamesCyclesAndReferencedDeletion() throws Exception {
        String code = newCode();
        JsonNode first = create(code, code);
        mvc.perform(post(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body(newCode(), code)))
                .andExpect(status().isConflict());
        long id = first.path("id").asLong();
        String cyclic = body(code, code).replace("\"type\":\"JOB\",", "")
                .replace("\"parent_id\":null", "\"parent_id\":" + id)
                .replace("\"change_reason\":\"통합 테스트\"", "\"change_reason\":\"순환\",\"version\":1");
        mvc.perform(put(URL + "/" + id).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(cyclic))
                .andExpect(status().isBadRequest());
        long gradeId = jdbc.queryForObject("SELECT cmmn_code_id FROM tb_cmmn_code WHERE code_val = 'GR00003'", Long.class);
        jdbc.update("UPDATE tb_employee SET position_code = 'GR00003' WHERE employee_id = (SELECT employee_id FROM tb_user WHERE login_id = 'admin')");
        mvc.perform(delete(URL + "/" + gradeId).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"change_reason\":\"참조 삭제\",\"version\":1}")).andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "admin")
    void bulkChangesAreAtomicAndVersioned() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
        JsonNode first = create(newCode(), "A_" + suffix), second = create(newCode(), "B_" + suffix);
        long a = first.path("id").asLong(), b = second.path("id").asLong();
        mvc.perform(patch(URL + "/use-status").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ids\":[" + a + ",99999999],\"use_yn\":\"N\",\"change_reason\":\"일괄\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(get(URL + "/" + a)).andExpect(jsonPath("$.data.use_yn").value("Y"));
        mvc.perform(patch(URL + "/use-status").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"ids\":[" + a + "," + b + "],\"use_yn\":\"N\",\"change_reason\":\"일괄\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").value(2));
        mvc.perform(put(URL + "/sort-order").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"JOB\",\"items\":[{\"id\":" + a + ",\"sort_order\":20,\"version\":2},{\"id\":" +
                        b + ",\"sort_order\":30,\"version\":1}]}")).andExpect(status().isConflict());
        mvc.perform(get(URL + "/" + a)).andExpect(jsonPath("$.data.sort_order").value(10));
        mvc.perform(put(URL + "/sort-order").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"type\":\"JOB\",\"items\":[{\"id\":" + a + ",\"sort_order\":20,\"version\":2},{\"id\":" +
                        b + ",\"sort_order\":30,\"version\":2}]}")).andExpect(status().isOk());
        mvc.perform(get(URL + "/" + a)).andExpect(jsonPath("$.data.version").value(3));
    }
}
