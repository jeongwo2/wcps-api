package com.ruda.wcp.module.dashboard;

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
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

/** 실제 H2 SQL·인가·HR 잠금·폐지·순환·부서장 및 결재 기본선을 검증한다. */
@SpringBootTest @AutoConfigureMockMvc @Transactional
class DepartmentWorkspaceIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    private static final String URL = "/api/departments";
    private void seed() {
        jdbc.update("INSERT INTO tb_dept(dept_id,dept_code,dept_nm,parent_id) VALUES(9900100,'D009900100','test-root',NULL),(9900101,'D009900101','test-child',9900100),(9900102,'D009900102','test-empty',NULL)");
    }
    private ObjectNode detail(long id) throws Exception {
        return (ObjectNode) json.readTree(mvc.perform(get(URL + "/" + id).with(user("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("data");
    }
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder update(long id, ObjectNode body) throws Exception {
        return put(URL + "/" + id).with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(body));
    }
    private long userId(String name) { return jdbc.queryForObject("SELECT user_id FROM tb_user WHERE login_id=?", Long.class, name); }
    private void move(String name, long dept) { jdbc.update("UPDATE tb_employee SET dept_id=? WHERE employee_id=(SELECT employee_id FROM tb_user WHERE login_id=?)", dept, name); }

    @Test void requiresServerAdministratorAndCsrf() throws Exception {
        mvc.perform(get(URL + "/tree")).andExpect(status().isUnauthorized());
        mvc.perform(get(URL + "/9900100/members").with(user("forged").roles("SYS_ADMIN"))).andExpect(status().isForbidden());
        mvc.perform(put(URL + "/order").with(user("admin")).contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}")).andExpect(status().isForbidden());
    }
    @Test void hrIdentityCannotBeOverriddenButPortalSettingsCanChange() throws Exception {
        seed(); jdbc.update("UPDATE tb_dept SET source_code='HR' WHERE dept_id=9900102");
        var body = detail(9900102); body.put("deptNm", "tampered"); body.put("sourceCode", "LOCAL");
        mvc.perform(update(9900102, body)).andExpect(status().isConflict());
        mvc.perform(patch(URL + "/9900102/status").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"useYn\":\"N\"}")).andExpect(status().isConflict());
        body = detail(9900102); body.put("portalVisibleYn", "N");
        mvc.perform(update(9900102, body)).andExpect(status().isOk()).andExpect(jsonPath("$.data.portalVisibleYn").value("N"));
        assertThat(jdbc.queryForObject("SELECT source_code FROM tb_dept WHERE dept_id=9900102", String.class)).isEqualTo("HR");
    }
    @Test void blocksDeactivationWithChildrenEmployeesAndConcurrentAssignments() throws Exception {
        seed();
        mvc.perform(patch(URL + "/9900100/status").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"useYn\":\"N\"}")).andExpect(status().isConflict());
        move("admin", 9900102);
        var body = detail(9900102); body.put("useYn", "N");
        mvc.perform(update(9900102, body)).andExpect(status().isConflict());
        move("admin", 9900101);
        jdbc.update("INSERT INTO tb_user_concurrent_post(user_id,dept_id,duty_code,start_date,created_by,updated_by) VALUES(?,9900102,'MEMBER','2020-01-01','test','test')", userId("admin"));
        mvc.perform(update(9900102, body)).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT use_yn FROM tb_dept WHERE dept_id=9900102", String.class)).isEqualTo("Y");
    }
    @Test void rejectsCyclesAndStaleWritesAndRollsBackBulkOrder() throws Exception {
        seed(); var root = detail(9900100); root.put("parentId", 9900101);
        mvc.perform(update(9900100, root)).andExpect(status().isBadRequest());
        var renameCode = detail(9900102); renameCode.put("deptCode", "D009900103");
        mvc.perform(update(9900102, renameCode)).andExpect(status().isBadRequest());
        var stale = detail(9900102); stale.put("version", "2000-01-01T00:00:00");
        mvc.perform(update(9900102, stale)).andExpect(status().isConflict());
        var first = detail(9900100);
        String body = "{\"items\":[{\"deptId\":9900100,\"sortOrdr\":88,\"version\":" + json.writeValueAsString(first.get("version").asText()) + "},{\"deptId\":9900102,\"sortOrdr\":99,\"version\":\"2000-01-01T00:00:00\"}]}";
        mvc.perform(put(URL + "/order").with(user("admin")).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("SELECT sort_ordr FROM tb_dept WHERE dept_id=9900100", Integer.class)).isZero();
    }
    @Test void memberListingIncludesStaffWithoutAccountAndConcurrentUsers() throws Exception {
        seed(); move("admin", 9900102);
        jdbc.update("INSERT INTO tb_employee(sys_id,employee_no,employee_nm,dept_id) VALUES(1,'UNISSUED-TEST','계정없는직원',9900102)");
        jdbc.update("INSERT INTO tb_user_concurrent_post(user_id,dept_id,duty_code,start_date,created_by,updated_by) VALUES(?,9900102,'MEMBER','2020-01-01','test','test')", userId("general"));
        mvc.perform(get(URL + "/9900102/members").with(user("admin"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(3));
        mvc.perform(get(URL + "/9900102/members").with(user("admin")).param("keyword", "UNISSUED-TEST"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(1)).andExpect(jsonPath("$.data.content[0].accountStatus").value("UNISSUED"));
        mvc.perform(get(URL + "/9900102/members").with(user("admin")).param("affiliation", "CONCURRENT"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.totalCount").value(1));
    }
    @Test void validatesHeadMembershipAndMapsDefaultApprovalLine() throws Exception {
        seed(); move("general", 9900102);
        var invalid = detail(9900102); invalid.put("managerChanged", true); invalid.put("managerUserId", userId("admin"));
        mvc.perform(update(9900102, invalid)).andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_dept_manager WHERE dept_id=9900102", Integer.class)).isZero();
        jdbc.update("INSERT INTO tb_user_concurrent_post(user_id,dept_id,duty_code,start_date,created_by,updated_by) VALUES(?,9900102,'MEMBER','2020-01-01','test','test')", userId("admin"));
        var body = detail(9900102); body.put("managerChanged", true); body.put("managerUserId", userId("admin")); body.put("approvalAutoYn", "Y");
        mvc.perform(update(9900102, body)).andExpect(status().isOk()).andExpect(jsonPath("$.data.managerUserId").value(userId("admin")));
        mvc.perform(get("/api/platform/approvals/default-line").with(user("general"))).andExpect(status().isOk()).andExpect(jsonPath("$.data[0]").value(userId("admin")));
        mvc.perform(get("/api/platform/approvals/default-line").with(user("admin"))).andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(0));
    }
    @Test void rejectsInvalidDatesAndReturnsRealExcel() throws Exception {
        seed(); var body = detail(9900102); body.put("validFrom", "2026-11-21"); body.put("validTo", "2026-01-01");
        mvc.perform(update(9900102, body)).andExpect(status().isBadRequest());
        byte[] bytes = mvc.perform(get(URL + "/export").with(user("admin"))).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(bytes[0]).isEqualTo((byte)'P'); assertThat(bytes[1]).isEqualTo((byte)'K');
    }
}
