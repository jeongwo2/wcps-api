package com.ruda.wcp.module.mywork.schedule.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** 명시적으로 요청한 경우 개발 MariaDB에서 일정 API를 검증하고 변경은 롤백한다. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
@EnabledIfEnvironmentVariable(named = "WCP_DEV_SCHEDULE_SMOKE", matches = "true")
@Transactional
class PersonalScheduleDevIntegrationTest {
    private static final String BASE = "/api/portal/schedules";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;

    @Test void monthlyQueryAndMutationsRespectOwnership() throws Exception {
        String actor = jdbc.queryForObject("SELECT login_id FROM tb_user WHERE use_yn='Y' AND status_code='ACTIVE' ORDER BY user_id LIMIT 1", String.class);
        String other = jdbc.queryForObject("SELECT login_id FROM tb_user WHERE use_yn='Y' AND status_code='ACTIVE' AND login_id<>? ORDER BY user_id LIMIT 1", String.class, actor);
        String title = "schedule-check-" + UUID.randomUUID();
        mvc.perform(get(BASE).param("month", "2026-11")).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE).with(user(actor)).param("month", "2026-13")).andExpect(status().isBadRequest());
        String created = mvc.perform(post(BASE).with(user(actor)).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(new Input("TODO", title, "2026-11-18", "09:30", "readiness check"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).path("data").path("id").asLong();
        String mine = mvc.perform(get(BASE).with(user(actor)).param("month", "2026-11"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(mine).path("data").findValuesAsText("title")).contains(title);
        String theirs = mvc.perform(get(BASE).with(user(other)).param("month", "2026-11"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(json.readTree(theirs).path("data").findValuesAsText("title")).doesNotContain(title);
        mvc.perform(patch(BASE + "/{id}/completion", id).with(user(other)).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(delete(BASE + "/{id}", id).with(user(other)).with(csrf())).andExpect(status().isNotFound());
        mvc.perform(patch(BASE + "/{id}/completion", id).with(user(actor)).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.done").value(true));
        mvc.perform(delete(BASE + "/{id}", id).with(user(actor)).with(csrf())).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_personal_schedule WHERE schedule_id=?", Long.class, id)).isZero();
    }
    private record Input(String kind, String title, String date, String time, String memo) {}
}

