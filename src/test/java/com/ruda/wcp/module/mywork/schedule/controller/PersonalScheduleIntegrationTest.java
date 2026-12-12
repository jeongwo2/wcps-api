package com.ruda.wcp.module.mywork.schedule.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** H2 개인 일정 저장과 사용자 격리 검증. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Transactional
class PersonalScheduleIntegrationTest {
    private static final String BASE = "/api/portal/schedules";
    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;

    @Test
    void personalScheduleLifecycleAndOwnership() throws Exception {
        String input = "{\"kind\":\"TODO\",\"title\":\"<script>일정</script>\",\"date\":\"2026-11-18\",\"time\":\"09:30\",\"memo\":\"메모\"}";
        String body = mvc.perform(post(BASE).with(user("admin")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(input))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.done").value(false))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).path("data").path("id").asLong();
        mvc.perform(get(BASE).with(user("admin")).param("month", "2026-11"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].title").value("<script>일정</script>"))
                .andExpect(jsonPath("$.data[0].time").value("09:30"));
        mvc.perform(get(BASE).with(user("admin")).param("month", "2026-12"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get(BASE).with(user("developer")).param("month", "2026-11"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(patch(BASE + "/{id}/completion", id).with(user("developer")).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(delete(BASE + "/{id}", id).with(user("developer")).with(csrf()))
                .andExpect(status().isNotFound());
        mvc.perform(patch(BASE + "/{id}/date", id).with(user("developer")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"date\":\"2026-12-01\",\"time\":\"10:45\"}"))
                .andExpect(status().isNotFound());
        mvc.perform(patch(BASE + "/{id}/completion", id).with(user("admin")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.done").value(true));
        mvc.perform(patch(BASE + "/{id}/date", id).with(user("admin")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"date\":\"2026-12-01\",\"time\":\"10:45\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.date").value("2026-12-01"))
                .andExpect(jsonPath("$.data.time").value("10:45")).andExpect(jsonPath("$.data.kind").value("TODO"))
                .andExpect(jsonPath("$.data.title").value("<script>일정</script>"))
                .andExpect(jsonPath("$.data.memo").value("메모")).andExpect(jsonPath("$.data.done").value(true));
        mvc.perform(get(BASE).with(user("admin")).param("month", "2026-11"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
        mvc.perform(get(BASE).with(user("admin")).param("month", "2026-12"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data[0].date").value("2026-12-01"));
        mvc.perform(patch(BASE + "/{id}/date", id).with(user("admin")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"date\":\"2026-12-02\",\"time\":\"\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.time").value(""));
        mvc.perform(delete(BASE + "/{id}", id).with(user("admin")).with(csrf())).andExpect(status().isOk());
        mvc.perform(get(BASE).with(user("admin")).param("month", "2026-11"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void authenticationValidationAndCsrfAreEnforced() throws Exception {
        mvc.perform(get(BASE).param("month", "2026-11")).andExpect(status().isUnauthorized());
        mvc.perform(get(BASE).with(user("admin")).param("month", "2026-13")).andExpect(status().isBadRequest());
        mvc.perform(get(BASE).with(user("admin")).param("month", "0000-01")).andExpect(status().isBadRequest());
        mvc.perform(get(BASE).with(user("admin")).param("month", "9999-12")).andExpect(status().isOk());
        mvc.perform(post(BASE).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"kind\":\"EVENT\",\"title\":\" \",\"date\":\"2026-11-18\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(BASE).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"kind\":\"EVENT\",\"title\":\"일정\",\"date\":\"0000-01-01\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(BASE).with(user("admin")).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(patch(BASE + "/1/date").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"date\":\"2026-11-18\"}")).andExpect(status().isUnauthorized());
        mvc.perform(patch(BASE + "/1/date").with(user("admin")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"date\":\"2026-11-18\"}")).andExpect(status().isForbidden());
        for (String invalid : new String[] {
                "{\"date\":\"2026-02-30\"}", "{\"date\":\"0000-01-01\"}", "{}",
                "{\"date\":\"2026-11-18\",\"time\":\"24:00\"}"}) {
            mvc.perform(patch(BASE + "/1/date").with(user("admin")).with(csrf())
                    .contentType(MediaType.APPLICATION_JSON).content(invalid)).andExpect(status().isBadRequest());
        }
        String event = mvc.perform(post(BASE).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"kind\":\"EVENT\",\"title\":\"일정\",\"date\":\"2026-11-18\"}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long eventId = json.readTree(event).path("data").path("id").asLong();
        mvc.perform(patch(BASE + "/{id}/completion", eventId).with(user("admin")).with(csrf()))
                .andExpect(status().isNotFound());
    }
}
