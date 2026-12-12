package com.ruda.wcp.module.dashboard;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/** 실제 Security·AuthMapper·H2를 통과하는 대시보드 전용 인가 및 응답 계약 검증. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Test
    void anonymousCannotReadEitherSummary() throws Exception {
        mvc.perform(get("/api/dashboard/admin")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/dashboard/developer")).andExpect(status().isUnauthorized());
    }

    @ParameterizedTest
    @CsvSource({"SYS_ADMIN,admin,200", "SYS_ADMIN,developer,200", "DEVELOPER,developer,200", "DEVELOPER,admin,403",
            "GENERAL,admin,403", "GENERAL,developer,403"})
    void authorizesByDatabaseRoleNotSessionAuthority(String role, String endpoint, int expected) throws Exception {
        assignRole(role, 1, "Y", "Y", null, null);
        var result = mvc.perform(get("/api/dashboard/" + endpoint).with(user("dashboard-test").roles("UNRELATED")))
                .andExpect(status().is(expected));
        if (expected == 200) {
            result.andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.code").value("OK"));
            if ("admin".equals(endpoint)) {
                result.andExpect(jsonPath("$.data.length()").value(4))
                        .andExpect(jsonPath("$.data.totalUsers").isNumber())
                        .andExpect(jsonPath("$.data.activeUsers").isNumber())
                        .andExpect(jsonPath("$.data.lockedUsers").isNumber())
                        .andExpect(jsonPath("$.data.todayUniqueUsers").isNumber());
            } else {
                result.andExpect(jsonPath("$.data.length()").value(3))
                        .andExpect(jsonPath("$.data.todayErrors").isNumber())
                        .andExpect(jsonPath("$.data.openErrors").isNumber())
                        .andExpect(jsonPath("$.data.failedBatches").isNumber())
                        .andExpect(jsonPath("$.data.integrationErrors").doesNotExist());
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"SYS_ADMIN", "DEVELOPER"})
    void rejectsForgedSessionRolesWithoutAssignment(String role) throws Exception {
        mvc.perform(get("/api/dashboard/developer").with(user("dashboard-no-assignment").roles(role)))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("COM_403"));
    }

    @ParameterizedTest
    @CsvSource({"SYS_ADMIN,admin", "DEVELOPER,developer"})
    void inclusiveRoleValidityBoundary(String role, String endpoint) throws Exception {
        LocalDate dbToday = jdbc.queryForObject("SELECT CURRENT_DATE", LocalDate.class);
        assignRole(role, 1, "Y", "Y", dbToday, dbToday);
        mvc.perform(get("/api/dashboard/" + endpoint).with(user("dashboard-test"))).andExpect(status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"SYS_ADMIN,admin,-2,-1", "SYS_ADMIN,admin,1,2", "DEVELOPER,developer,-2,-1", "DEVELOPER,developer,1,2"})
    void rejectsExpiredAndFutureAssignments(String role, String endpoint, int startOffset, int endOffset) throws Exception {
        LocalDate dbToday = jdbc.queryForObject("SELECT CURRENT_DATE", LocalDate.class);
        assignRole(role, 1, "Y", "Y", dbToday.plusDays(startOffset), dbToday.plusDays(endOffset));
        mvc.perform(get("/api/dashboard/" + endpoint).with(user("dashboard-test"))).andExpect(status().isForbidden());
    }

    @ParameterizedTest
    @CsvSource({"SYS_ADMIN,admin,N,Y,1", "SYS_ADMIN,admin,Y,N,1", "SYS_ADMIN,admin,Y,Y,2",
            "DEVELOPER,developer,N,Y,1", "DEVELOPER,developer,Y,N,1", "DEVELOPER,developer,Y,Y,2"})
    void rejectsInactiveUsersRolesAndOtherSystems(String role, String endpoint, String userUse, String roleUse, long sysId) throws Exception {
        assignRole(role, sysId, userUse, roleUse, null, null);
        mvc.perform(get("/api/dashboard/" + endpoint).with(user("dashboard-test"))).andExpect(status().isForbidden());
    }

    private void assignRole(String role, long sysId, String userUse, String roleUse, LocalDate from, LocalDate to) {
        jdbc.update("INSERT INTO tb_user (login_id, user_nm, use_yn) VALUES ('dashboard-test', '대시보드 테스트', ?)", userUse);
        Long userId = jdbc.queryForObject("SELECT user_id FROM tb_user WHERE login_id = 'dashboard-test'", Long.class);
        Integer exists = jdbc.queryForObject(
                "SELECT COUNT(*) FROM tb_author_grp WHERE sys_id = ? AND author_grp_code = ?", Integer.class, sysId, role);
        if (exists == 0) {
            jdbc.update("INSERT INTO tb_author_grp (sys_id, author_grp_code, author_grp_nm) VALUES (?, ?, '대시보드 테스트')", sysId, role);
        }
        jdbc.update("UPDATE tb_author_grp SET use_yn = ? WHERE sys_id = ? AND author_grp_code = ?", roleUse, sysId, role);
        Long roleId = jdbc.queryForObject("SELECT author_grp_id FROM tb_author_grp WHERE sys_id = ? AND author_grp_code = ?", Long.class, sysId, role);
        jdbc.update("INSERT INTO tb_user_author (user_id, sys_id, author_grp_id, valid_from, valid_to) VALUES (?, ?, ?, ?, ?)",
                userId, sysId, roleId, from, to);
    }
}
