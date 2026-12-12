package com.ruda.wcp.module.access.role.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import com.ruda.wcp.module.access.role.dto.request.MenuPermissionSaveRequest.MenuPermissionItem;
import com.ruda.wcp.module.access.role.dto.request.RoleSearchRequest;
import com.ruda.wcp.module.access.role.model.AuthorGroup;
import com.ruda.wcp.global.util.CamelHashMap;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RoleMapperTest {

    @Autowired
    private RoleMapper roleMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("권한그룹 검색, 메뉴 계층 조회 및 메뉴 권한 일괄 upsert")
    void roleAndMenuPermissions() {
        AuthorGroup role = new AuthorGroup();
        role.setAuthorGrpCode("ROLE_MAPPER_TEST");
        role.setAuthorGrpNm("매퍼 테스트");
        role.setDataScopeCode("ALL");
        role.setUseYn("Y");
        role.markCreatedBy("tester");
        roleMapper.insertRole(role);

        // 새 권한그룹은 이 플랫폼(WCP) 시스템 소속으로 저장되고, 코드 중복은 같은 시스템 안에서 확인한다
        assertThat(jdbcTemplate.queryForObject(
                "SELECT s.sys_code FROM tb_author_grp g JOIN tb_sys s ON s.sys_id = g.sys_id WHERE g.author_grp_id = ?",
                String.class, role.getAuthorGrpId())).isEqualTo("WCP");
        assertThat(roleMapper.countRoleCode("ROLE_MAPPER_TEST", null)).isEqualTo(1);

        RoleSearchRequest condition = new RoleSearchRequest();
        condition.setKeyword("MAPPER_TEST");
        assertThat(roleMapper.selectRoleList(condition))
                .extracting(AuthorGroup::getAuthorGrpCode)
                .containsExactly("ROLE_MAPPER_TEST");

        String systemCode = "SYS_ROLE_MAPPER_TEST";
        jdbcTemplate.update(
                "INSERT INTO tb_sys (sys_code, sys_nm, use_yn) VALUES (?, ?, 'Y')",
                systemCode,
                "권한 매퍼 테스트");
        Long systemId = jdbcTemplate.queryForObject(
                "SELECT sys_id FROM tb_sys WHERE sys_code = ?",
                Long.class,
                systemCode);
        jdbcTemplate.update(
                "INSERT INTO tb_menu (sys_id, menu_code, menu_nm, sort_ordr) VALUES (?, ?, ?, 1)",
                systemId,
                "ROLE_PARENT_TEST",
                "테스트 폴더");
        Long parentId = jdbcTemplate.queryForObject(
                "SELECT menu_id FROM tb_menu WHERE sys_id = ? AND menu_code = ?",
                Long.class,
                systemId,
                "ROLE_PARENT_TEST");
        jdbcTemplate.update(
                "INSERT INTO tb_menu (sys_id, parent_menu_id, menu_code, menu_nm, menu_url, sort_ordr) "
                        + "VALUES (?, ?, ?, ?, ?, 1)",
                systemId,
                parentId,
                "ROLE_CHILD_TEST",
                "테스트 화면",
                "/role/test");
        Long childId = jdbcTemplate.queryForObject(
                "SELECT menu_id FROM tb_menu WHERE sys_id = ? AND menu_code = ?",
                Long.class,
                systemId,
                "ROLE_CHILD_TEST");

        MenuPermissionItem parentPermission = permission(parentId, "Y", "N");
        MenuPermissionItem childPermission = permission(childId, "N", "Y");
        List<MenuPermissionItem> permissions = List.of(parentPermission, childPermission);
        assertThat(roleMapper.countActiveMenus(List.of(parentId, childId))).isEqualTo(2);
        assertThat(roleMapper.upsertMenuPermissions(role.getAuthorGrpId(), permissions, "tester")).isEqualTo(2);

        List<CamelHashMap> menus = roleMapper.selectMenuPermissions(role.getAuthorGrpId());
        assertThat(menus)
                .filteredOn(menu -> childId.equals(menu.getLong("menuId")))
                .singleElement()
                .satisfies(menu -> {
                    assertThat(menu.getLong("parentMenuId")).isEqualTo(parentId);
                    assertThat(menu.getString("menuNm")).isEqualTo("테스트 화면");
                    assertThat(menu.getString("menuPath")).isEqualTo("/role/test");
                    assertThat(menu.getString("inquireYn")).isEqualTo("N");
                    assertThat(menu.getString("createYn")).isEqualTo("Y");
                    assertThat(menu.getString("updateYn")).isEqualTo("N");
                });

        childPermission.setCreateYn("N");
        childPermission.setUpdateYn("Y");
        childPermission.setExportYn("Y");
        roleMapper.upsertMenuPermissions(role.getAuthorGrpId(), List.of(childPermission), "editor");
        roleMapper.deleteMenuPermissionsNotIn(role.getAuthorGrpId(), List.of(childId));

        List<CamelHashMap> updated = roleMapper.selectMenuPermissions(role.getAuthorGrpId());
        assertThat(updated)
                .filteredOn(menu -> childId.equals(menu.getLong("menuId")))
                .singleElement()
                .satisfies(menu -> {
                    assertThat(menu.getString("createYn")).isEqualTo("N");
                    assertThat(menu.getString("updateYn")).isEqualTo("Y");
                    assertThat(menu.getString("exportYn")).isEqualTo("Y");
                });
        assertThat(updated)
                .filteredOn(menu -> parentId.equals(menu.getLong("menuId")))
                .singleElement()
                .satisfies(menu -> {
                    assertThat(menu.getString("inquireYn")).isEqualTo("N");
                    assertThat(menu.getString("createYn")).isEqualTo("N");
                });
    }

    @Test
    @DisplayName("권한그룹 선택 목록은 사용 중인 그룹만 반환한다")
    void selectActiveRoleOptions() {
        AuthorGroup active = role("ROLE_OPTION_ON", "Y");
        AuthorGroup inactive = role("ROLE_OPTION_OFF", "N");
        roleMapper.insertRole(active);
        roleMapper.insertRole(inactive);

        assertThat(roleMapper.selectActiveRoleOptions())
                .extracting(row -> row.getString("authorGrpCode"))
                .contains("ROLE_OPTION_ON")
                .doesNotContain("ROLE_OPTION_OFF");
    }

    private static AuthorGroup role(String code, String useYn) {
        AuthorGroup role = new AuthorGroup();
        role.setAuthorGrpCode(code);
        role.setAuthorGrpNm(code);
        role.setDataScopeCode("ALL");
        role.setUseYn(useYn);
        role.markCreatedBy("tester");
        return role;
    }

    private static MenuPermissionItem permission(Long menuId, String inquireYn, String createYn) {
        MenuPermissionItem permission = new MenuPermissionItem();
        permission.setMenuId(menuId);
        permission.setInquireYn(inquireYn);
        permission.setCreateYn(createYn);
        permission.setUpdateYn("N");
        permission.setDeleteYn("N");
        permission.setExportYn("N");
        return permission;
    }
}
