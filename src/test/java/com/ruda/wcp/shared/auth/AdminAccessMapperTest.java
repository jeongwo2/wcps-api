package com.ruda.wcp.shared.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

/*
 * 예제 데이터(db/local/h2_base_data.sql): 시스템 WCP(sys_id 1)·SCM(2), WCP 의 SYS_ADMIN 권한그룹(author_grp_id 1)
 * [주의] 같은 트랜잭션에서는 MyBatis 1차 캐시가 동일 SELECT 결과를 재사용한다.
 *        JdbcTemplate 변경은 캐시를 비우지 않으므로, 상태별 확인은 테스트 메서드(=새 세션)를 나눠서 한다.
 */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AdminAccessMapperTest {

    private static final String LOGIN_ID = "admin-access-mapper-test";
    private static final long WCP_SYS_ID = 1L;
    private static final long SCM_SYS_ID = 2L;

    @Autowired
    private AdminAccessMapper adminAccessMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("사용 중인 사용자에게 WCP 의 사용 중인 SYS_ADMIN 이 있으면 관리자")
    void activeAdmin() {
        assignAdmin("Y", "Y", WCP_SYS_ID);
        assertThat(adminAccessMapper.countAdminAssignments(LOGIN_ID)).isEqualTo(1);
    }

    @Test
    @DisplayName("SYS_ADMIN 권한그룹이 미사용이면 관리자가 아니다")
    void inactiveRole() {
        assignAdmin("Y", "N", WCP_SYS_ID);
        assertThat(adminAccessMapper.countAdminAssignments(LOGIN_ID)).isZero();
    }

    @Test
    @DisplayName("사용자 계정이 미사용이면 관리자가 아니다")
    void inactiveUser() {
        assignAdmin("N", "Y", WCP_SYS_ID);
        assertThat(adminAccessMapper.countAdminAssignments(LOGIN_ID)).isZero();
    }

    @Test
    @DisplayName("다른 시스템(SCM)의 SYS_ADMIN 은 이 플랫폼 관리자가 아니다")
    void otherSystemAdmin() {
        assignAdmin("Y", "Y", SCM_SYS_ID);
        assertThat(adminAccessMapper.countAdminAssignments(LOGIN_ID)).isZero();
    }

    /** 시스템의 SYS_ADMIN 권한그룹(없으면 생성)을 테스트 사용자에게 부여한다. */
    private void assignAdmin(String userUseYn, String roleUseYn, long sysId) {
        Integer exists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_author_grp WHERE sys_id = ? AND author_grp_code = 'SYS_ADMIN'", Integer.class, sysId);
        if (exists == null || exists == 0) {
            jdbcTemplate.update(
                    "INSERT INTO tb_author_grp (sys_id, author_grp_code, author_grp_nm) VALUES (?, 'SYS_ADMIN', '시스템 운영자')", sysId);
        }
        jdbcTemplate.update("UPDATE tb_author_grp SET use_yn = ? WHERE sys_id = ? AND author_grp_code = 'SYS_ADMIN'", roleUseYn, sysId);
        Long roleId = jdbcTemplate.queryForObject(
                "SELECT author_grp_id FROM tb_author_grp WHERE sys_id = ? AND author_grp_code = 'SYS_ADMIN'", Long.class, sysId);
        jdbcTemplate.update(
                "INSERT INTO tb_user (login_id, user_nm, password_hash, use_yn) VALUES (?, '관리자 테스트', 'not-a-real-hash', ?)",
                LOGIN_ID, userUseYn);
        Long userId = jdbcTemplate.queryForObject("SELECT user_id FROM tb_user WHERE login_id = ?", Long.class, LOGIN_ID);
        jdbcTemplate.update("INSERT INTO tb_user_author (user_id, sys_id, author_grp_id) VALUES (?, ?, ?)", userId, sysId, roleId);
    }
}
