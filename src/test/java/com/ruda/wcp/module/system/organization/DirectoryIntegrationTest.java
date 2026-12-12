package com.ruda.wcp.module.system.organization;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DirectoryIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void grantDirectoryMenuToGeneral() {
        Long generalId = jdbc.queryForObject("SELECT user_id FROM tb_user WHERE login_id = 'general'", Long.class);
        jdbc.update("""
                INSERT INTO tb_author_grp(sys_id, author_grp_code, author_grp_nm, created_by, updated_by)
                VALUES(1, 'DIR_TEST', 'Directory test role', 'test', 'test')
                """);
        Long roleId = jdbc.queryForObject(
                "SELECT author_grp_id FROM tb_author_grp WHERE author_grp_code = 'DIR_TEST'", Long.class);
        Long menuId = jdbc.queryForObject(
                "SELECT menu_id FROM tb_menu WHERE sys_id = 1 AND menu_code = 'CDV_ORG_DIR'", Long.class);
        jdbc.update("""
                INSERT INTO tb_user_author(user_id, sys_id, author_grp_id, valid_from)
                VALUES(?, 1, ?, CURRENT_DATE)
                """, generalId, roleId);
        jdbc.update("""
                INSERT INTO tb_author_menu(author_grp_id, menu_id, inquire_yn, created_by, updated_by)
                VALUES(?, ?, 'Y', 'test', 'test')
                """, roleId, menuId);
    }

    @Test
    void requiresAuthenticationAndDirectoryPermission() throws Exception {
        mvc.perform(get("/api/user-directory/departments"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/user-directory/departments").with(user("unknown-account")))
                .andExpect(status().isForbidden());
    }

    @Test
    void returnsOnlyPublicWorkContactFieldsAndRecordsAValidSearch() throws Exception {
        jdbc.update("""
                INSERT INTO tb_dept(dept_id, dept_code, dept_nm, portal_visible_yn)
                VALUES(9900999, 'D999999999', '디렉터리 테스트부', 'Y')
                """);
        jdbc.update("""
                INSERT INTO tb_employee(employee_id, sys_id, employee_no, employee_nm, dept_id, extension_no)
                VALUES(9900999, 1, 'DIR-TEST-1', '디렉터리 테스트', 9900999, '9988776655')
                """);

        mvc.perform(get("/api/user-directory/employees")
                        .with(user("general"))
                        .param("keyword", "9988776655"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.data.content[0].employeeNm").value("디렉터리 테스트"))
                .andExpect(jsonPath("$.data.content[0].extensionNo").value("9988776655"))
                .andExpect(jsonPath("$.data.content[0].deptNm").isNotEmpty())
                .andExpect(jsonPath("$.data.content[0].loginId").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].employeeNo").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].mobileNo").doesNotExist())
                .andExpect(jsonPath("$.data.content[0].email").doesNotExist());
    }

    @Test
    void hidesVisibleChildWhenItsParentIsNotPublished() throws Exception {
        jdbc.update("""
                INSERT INTO tb_dept(dept_id, dept_code, dept_nm, portal_visible_yn)
                VALUES(9901000, 'D999999998', '비공개 상위부서', 'N')
                """);
        jdbc.update("""
                INSERT INTO tb_dept(dept_id, parent_id, dept_code, dept_nm, portal_visible_yn)
                VALUES(9901001, 9901000, 'D999999997', '노출 하위부서', 'Y')
                """);
        jdbc.update("""
                INSERT INTO tb_employee(employee_id, sys_id, employee_no, employee_nm, dept_id, extension_no)
                VALUES(9901001, 1, 'DIR-TEST-2', '비공개 조직 직원', 9901001, '9876')
                """);

        mvc.perform(get("/api/user-directory/departments").with(user("general")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$..deptId", not(hasItem(9901000))))
                .andExpect(jsonPath("$..deptId", not(hasItem(9901001))));
        mvc.perform(get("/api/user-directory/employees").with(user("general")).param("keyword", "9876"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalCount").value(0));
    }

    @Test
    void validatesDirectorySearchBounds() throws Exception {
        mvc.perform(get("/api/user-directory/employees")
                        .with(user("general"))
                        .param("size", "101"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/user-directory/employees")
                        .with(user("general"))
                        .param("keyword", "x".repeat(101)))
                .andExpect(status().isBadRequest());
    }
}
