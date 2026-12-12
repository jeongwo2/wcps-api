package com.ruda.wcp.module.system.user.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.organization.mapper.DepartmentMapper;
import com.ruda.wcp.module.system.user.dto.request.UserSearchRequest;
import com.ruda.wcp.module.system.user.dto.request.UserSortType;
import com.ruda.wcp.module.system.user.model.User;
import com.ruda.wcp.shared.log.LogMapper;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserMapperTest {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private DepartmentMapper departmentMapper;

    @Autowired
    private LogMapper logMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long deptId;
    private Long roleA;
    private Long roleB;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("INSERT INTO tb_dept (dept_code, dept_nm, use_yn) VALUES ('D999000002', '사용자테스트부', 'Y')");
        jdbcTemplate.update("INSERT INTO tb_dept (dept_code, dept_nm, use_yn) VALUES ('D999000003', '폐지부서', 'N')");
        deptId = jdbcTemplate.queryForObject("SELECT dept_id FROM tb_dept WHERE dept_code = 'D999000002'", Long.class);
        // 예제 데이터의 시스템 WCP(sys_id 1) 소속 권한그룹
        jdbcTemplate.update("INSERT INTO tb_author_grp (sys_id, author_grp_code, author_grp_nm, use_yn) VALUES (1, 'USR_ROLE_A', 'A', 'Y')");
        jdbcTemplate.update("INSERT INTO tb_author_grp (sys_id, author_grp_code, author_grp_nm, use_yn) VALUES (1, 'USR_ROLE_B', 'B', 'N')");
        roleA = jdbcTemplate.queryForObject("SELECT author_grp_id FROM tb_author_grp WHERE author_grp_code = 'USR_ROLE_A'", Long.class);
        roleB = jdbcTemplate.queryForObject("SELECT author_grp_id FROM tb_author_grp WHERE author_grp_code = 'USR_ROLE_B'", Long.class);
    }

    @Test
    @DisplayName("등록 → 검색·건수 → 상세(부서명·상태명, 비밀번호 제외) → 권한 조회")
    void insertAndSearch() {
        User user = newUser("mapper.user1", "김매퍼");
        assertThat(userMapper.insertUser(user)).isEqualTo(1);
        assertThat(user.getUserId()).isNotNull();
        userMapper.insertUserAuthors(user.getUserId(), List.of(roleA), "tester");

        UserSearchRequest condition = new UserSearchRequest();
        condition.setKeyword("mapper.user");
        condition.setDeptId(deptId);
        condition.setAuthorGrpId(roleA);
        condition.setLockYn("N");
        condition.setSort(UserSortType.DEPT_NM);
        assertThat(userMapper.countUserList(condition)).isEqualTo(1);
        assertThat(userMapper.selectUserList(condition))
                .singleElement()
                .satisfies(row -> {
                    assertThat(row.getString("loginId")).isEqualTo("mapper.user1");
                    assertThat(row.getString("deptNm")).isEqualTo("사용자테스트부");
                    assertThat(row.containsKey("email")).isFalse();
                });

        CamelHashMap detail = userMapper.selectUserDetail(user.getUserId()).orElseThrow();
        assertThat(detail.getString("statusCode")).isEqualTo("ACTIVE");
        assertThat(detail.getString("statusNm")).isEqualTo("정상");
        assertThat(detail.getString("authTypeCode")).isEqualTo("LOCAL");
        assertThat(detail.getString("email")).isEqualTo("mapper@example.com");
        assertThat(detail.getInteger("passwordErrCnt")).isZero();
        assertThat(detail.containsKey("passwordHash")).isFalse();
        assertThat(userMapper.selectUserRoles(user.getUserId()))
                .extracting(row -> row.getString("authorGrpCode"))
                .containsExactly("USR_ROLE_A");
        // 사용자 권한의 sys_id 는 권한그룹 소속 시스템(WCP = 1)으로 채워진다
        assertThat(jdbcTemplate.queryForObject("SELECT sys_id FROM tb_user_author WHERE user_id = ?", Long.class, user.getUserId()))
                .isEqualTo(1L);
        assertThat(userMapper.selectUserExportList(condition))
                .singleElement()
                .satisfies(row -> assertThat(row.getString("mobileNo")).isEqualTo("010-1234-5678"));
    }

    @Test
    @DisplayName("ID 중복·부서·권한그룹 사용 여부 확인")
    void validationQueries() {
        userMapper.insertUser(newUser("mapper.dup", "중복"));

        assertThat(userMapper.countLoginId("mapper.dup")).isEqualTo(1);
        assertThat(userMapper.countLoginId("mapper.none")).isZero();
        assertThat(departmentMapper.countActiveDepartment(deptId)).isEqualTo(1);
        Long offDept = jdbcTemplate.queryForObject("SELECT dept_id FROM tb_dept WHERE dept_code = 'D999000003'", Long.class);
        assertThat(departmentMapper.countActiveDepartment(offDept)).isZero();
        assertThat(userMapper.countActiveRoles(List.of(roleA, roleB))).isEqualTo(1);
        assertThat(departmentMapper.selectDepartmentList(false))
                .extracting(row -> row.getString("deptCode"))
                .contains("D999000002")
                .doesNotContain("D999000003");
    }

    @Test
    @DisplayName("버전값이 일치할 때만 수정되고, 수정 후 버전값이 바뀐다")
    void optimisticLock() {
        User user = newUser("mapper.lock", "잠금");
        userMapper.insertUser(user);
        LocalDateTime version = userMapper.selectUserVersion(user.getUserId());

        User change = newUser("mapper.lock", "변경됨");
        change.setUserId(user.getUserId());
        change.markUpdatedBy("editor");
        assertThat(userMapper.updateUser(change, version.minusSeconds(1))).isZero();

        jdbcTemplate.update("UPDATE tb_user SET updated_at = ? WHERE user_id = ?", version.minusMinutes(1), user.getUserId());
        LocalDateTime current = userMapper.selectUserVersion(user.getUserId());
        assertThat(userMapper.updateUser(change, current)).isEqualTo(1);
        assertThat(userMapper.selectUserVersion(user.getUserId())).isNotEqualTo(current);
        assertThat(userMapper.selectUserDetail(user.getUserId()).orElseThrow().getString("userNm")).isEqualTo("변경됨");
    }

    @Test
    @DisplayName("잠긴 계정만 해제되고 잠김 상태는 정상으로, 이력은 수행자 기준으로 기록된다")
    void unlockAndAccessLog() {
        User user = newUser("mapper.locked", "잠김");
        userMapper.insertUser(user);
        jdbcTemplate.update("UPDATE tb_user SET lock_yn = 'Y', status_code = 'LOCKED', password_err_cnt = 5, "
                + "locked_at = CURRENT_TIMESTAMP(3) WHERE user_id = ?", user.getUserId());

        assertThat(userMapper.selectUnlockTargets(List.of(user.getUserId())))
                .singleElement()
                .satisfies(row -> assertThat(row.getString("lockYn")).isEqualTo("Y"));
        assertThat(userMapper.unlockUser(user.getUserId(), "LOCKED", "ACTIVE", "admin")).isEqualTo(1);
        assertThat(userMapper.unlockUser(user.getUserId(), "LOCKED", "ACTIVE", "admin")).isZero();
        CamelHashMap detail = userMapper.selectUserDetail(user.getUserId()).orElseThrow();
        assertThat(detail.getString("lockYn")).isEqualTo("N");
        assertThat(detail.getString("statusCode")).isEqualTo("ACTIVE");
        assertThat(detail.getInteger("passwordErrCnt")).isZero();
        assertThat(detail.get("lockedAt")).isNull();

        String targetId = String.valueOf(user.getUserId());
        assertThat(logMapper.insertPersonalDataAccessLog(accessLog("mapper.locked", targetId))).isEqualTo(1);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tb_sys_log h JOIN tb_sys s ON s.sys_id = h.sys_id "
                        + "WHERE s.sys_code = 'WCP' AND h.target_type = 'USER' AND h.target_id = ? AND h.log_cat_cd = 'PII' AND h.log_type_code = 'UNLOCK' "
                        + "AND h.result_code = 'SUCCESS' AND h.trace_id = 'trace-test'",
                Integer.class, targetId)).isEqualTo(1);
        assertThat(logMapper.insertPersonalDataAccessLog(accessLog("not-exists", "1"))).isZero();
    }

    @Test
    @DisplayName("권한 회수는 지정한 권한그룹만 삭제한다")
    void deleteUserAuthors() {
        User user = newUser("mapper.roles", "권한");
        userMapper.insertUser(user);
        userMapper.insertUserAuthors(user.getUserId(), List.of(roleA, roleB), "tester");

        assertThat(userMapper.deleteUserAuthors(user.getUserId(), List.of(roleB))).isEqualTo(1);
        assertThat(userMapper.selectUserAuthorGrpIds(user.getUserId())).containsExactly(roleA);
    }

    private static CamelHashMap accessLog(String loginId, String targetId) {
        return new CamelHashMap()
                .set("loginId", loginId)
                .set("targetType", "USER")
                .set("targetId", targetId)
                .set("actionCode", "UNLOCK")
                .set("purposeDesc", "[계정 잠금 해제] 테스트")
                .set("connectIp", "127.0.0.1")
                .set("traceId", "trace-test");
    }

    private User newUser(String loginId, String userNm) {
        User user = new User();
        user.setLoginId(loginId);
        user.setUserNm(userNm);
        user.setPasswordHash("not-a-real-hash");
        user.setDeptId(deptId);
        user.setEmail("mapper@example.com");
        user.setMobileNo("010-1234-5678");
        user.setUseYn("Y");
        user.markCreatedBy("tester");
        return user;
    }
}
