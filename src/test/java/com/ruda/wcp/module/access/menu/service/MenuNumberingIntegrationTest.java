package com.ruda.wcp.module.access.menu.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.BDDMockito.given;
import java.time.LocalDateTime;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.SaveResponse;
import com.ruda.wcp.module.access.menu.dto.request.MenuBaseRequest;
import com.ruda.wcp.module.access.menu.dto.request.MenuUpdateRequest;
import com.ruda.wcp.shared.auth.AdministratorChecker;

/** 실제 H2 FK를 켠 상태로 등록·상위 이동·낙관적 잠금·참조 보존을 검증한다. */
@SpringBootTest(properties={"decorator.datasource.enabled=false",
    "spring.sql.init.data-locations=classpath:db/local/h2_base_data.sql,classpath:db/local/seed/CHANGESQL_2026-11.sql,classpath:db/local/menu-id/P20261117_menu_ids_9_digits.sql"})
@ActiveProfiles("local")
@Transactional
class MenuNumberingIntegrationTest {
    @Autowired MenuService service;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean AdministratorChecker administrator;

    @BeforeEach void administrator() { given(administrator.requireAdministrator()).willReturn("menu-id-test"); }

    private MenuBaseRequest request(String code, Long parent) {
        var request = new MenuBaseRequest();
        fill(request,code,parent);
        return request;
    }
    private void fill(MenuBaseRequest request,String code,Long parent) {
        request.setMenuCode(code);request.setMenuNm(code);request.setParentMenuId(parent);
        request.setMenuTypeCode("group");request.setSortOrdr(1);request.setDisplayYn("Y");request.setUseYn("Y");
    }
    private MenuUpdateRequest update(String code,Long parent,LocalDateTime version) {
        var request=new MenuUpdateRequest();fill(request,code,parent);request.setVersion(version);return request;
    }
    private SaveResponse create(String code,Long parent) { return service.createMenu(1L,request(code,parent)); }

    @Test void reparentMovesSubtreeAndAllReferencesWithForeignKeysEnabled() {
        var first=create("TEST_ID_ROOT",null);
        var second=create("TEST_ID_ROOT2",null);
        var child=create("TEST_ID_CHILD",first.id());
        var grandchild=create("TEST_ID_DETAIL",child.id());
        jdbc.update("INSERT INTO tb_author_menu(author_grp_id,menu_id) VALUES(1,?)",child.id());
        jdbc.update("INSERT INTO tb_menu_prog(menu_id,prog_id) VALUES(?,1)",child.id());
        jdbc.update("UPDATE tb_sys_log SET menu_id=? WHERE log_seq=200001",grandchild.id());
        var moved=service.updateMenu(1L,child.id(),update("TEST_ID_CHILD",second.id(),child.version()));
        assertThat(MenuIdPolicy.parent(moved.id())).isEqualTo(second.id());
        Long detail=jdbc.queryForObject("SELECT menu_id FROM tb_menu WHERE menu_code='TEST_ID_DETAIL'",Long.class);
        assertThat(MenuIdPolicy.parent(detail)).isEqualTo(moved.id());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_menu WHERE menu_id IN (?,?)",Integer.class,child.id(),grandchild.id())).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_author_menu WHERE menu_id=?",Integer.class,moved.id())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_menu_prog WHERE menu_id=?",Integer.class,moved.id())).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT menu_id FROM tb_sys_log WHERE log_seq=200001",Long.class)).isEqualTo(detail);
    }
    @Test void rejectsStaleVersionBeforeMovingAnyReference() {
        var first=create("TEST_STALE_ROOT",null);
        var second=create("TEST_STALE_ROOT2",null);
        var child=create("TEST_STALE_CHILD",first.id());
        assertThatThrownBy(()->service.updateMenu(1L,child.id(),update("TEST_STALE_CHILD",second.id(),child.version().minusSeconds(1))))
            .isInstanceOf(BusinessException.class);
        assertThat(jdbc.queryForObject("SELECT parent_menu_id FROM tb_menu WHERE menu_id=?",Long.class,child.id())).isEqualTo(first.id());
    }
    @Test void rejectsFourthLevelWithoutInsertingAnyMenu() {
        var root=create("TEST_DEPTH_ROOT",null);
        var child=create("TEST_DEPTH_CHILD",root.id());
        var detail=create("TEST_DEPTH_DETAIL",child.id());
        int count=jdbc.queryForObject("SELECT COUNT(*) FROM tb_menu",Integer.class);
        assertThatThrownBy(()->create("TEST_DEPTH_INVALID",detail.id())).isInstanceOf(BusinessException.class);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM tb_menu",Integer.class)).isEqualTo(count);
    }

    @Test void localSeedUsesNineDigitIdsWithMatchingParents() {
        for(var row:jdbc.queryForList("SELECT menu_id,parent_menu_id FROM tb_menu")) {
            long id=((Number)row.get("menu_id")).longValue();
            Long parent=row.get("parent_menu_id")==null?null:((Number)row.get("parent_menu_id")).longValue();
            assertThat(MenuIdPolicy.parent(id)).isEqualTo(parent);
        }
    }

    @Test
    @Transactional(propagation=Propagation.NOT_SUPPORTED)
    void concurrentRegistrationsReceiveDifferentSiblingIds() throws Exception {
        var executor=Executors.newFixedThreadPool(2);
        try {
            var first=executor.submit(()->create("TEST_PARALLEL_A",101000000L));
            var second=executor.submit(()->create("TEST_PARALLEL_B",101000000L));
            Long firstId=first.get(15,TimeUnit.SECONDS).id();
            Long secondId=second.get(15,TimeUnit.SECONDS).id();
            assertThat(firstId).isNotEqualTo(secondId);
            assertThat(MenuIdPolicy.parent(firstId)).isEqualTo(101000000L);
            assertThat(MenuIdPolicy.parent(secondId)).isEqualTo(101000000L);
        } finally {
            executor.shutdownNow();
            jdbc.update("DELETE FROM tb_menu WHERE menu_code IN ('TEST_PARALLEL_A','TEST_PARALLEL_B')");
        }
    }
}
