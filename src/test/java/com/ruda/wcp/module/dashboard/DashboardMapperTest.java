package com.ruda.wcp.module.dashboard;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.dashboard.mapper.DashboardMapper;

/** H2 실제 SQL의 밀리초 경계·중복 제거·계정 상태·시스템별 데이터 범위를 검증한다. */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class DashboardMapperTest {

    private static final LocalDateTime FROM = LocalDateTime.of(2026, 11, 18, 0, 0);
    private static final LocalDateTime TO = FROM.plusDays(1);
    @Autowired DashboardMapper mapper;
    @Autowired JdbcTemplate jdbc;

    @Test
    void countsAccountStatesAndDistinctSuccessfulLoginsAtExactBoundaries() {
        long baseline = jdbc.queryForObject("SELECT COUNT(*) FROM tb_user", Long.class);
        jdbc.update("UPDATE tb_user SET use_yn = 'N'");
        jdbc.update("DELETE FROM tb_sys_log WHERE log_cat_cd = 'ACCESS'");
        long active = account("active", "ACTIVE", "Y", "N");
        long locked = account("locked", "ACTIVE", "Y", "Y");
        account("dormant", "DORMANT", "Y", "N");
        long disabled = account("disabled", "ACTIVE", "N", "Y");
        account("status-locked", "LOCKED", "Y", "N");
        login(active, "LOGIN", "SUCCESS", FROM);
        login(active, "LOGIN", "SUCCESS", FROM.plusHours(12));
        login(disabled, "LOGIN", "SUCCESS", TO.minusNanos(1_000_000));
        login(locked, "LOGIN", "FAIL", FROM);
        login(locked, "LOGOUT", "SUCCESS", FROM);
        login(locked, "LOGIN", "SUCCESS", FROM.minusNanos(1_000_000));
        login(locked, "LOGIN", "SUCCESS", TO);
        login(null, "LOGIN", "SUCCESS", FROM);

        CamelHashMap row = mapper.selectAdminSummary(FROM, TO);
        assertThat(row.getLong("totalUsers")).isEqualTo(baseline + 5);
        assertThat(row.getLong("activeUsers")).isEqualTo(1);
        assertThat(row.getLong("lockedUsers")).isEqualTo(1);
        assertThat(row.getLong("todayUniqueUsers")).isEqualTo(2);
    }

    @Test
    void countsAllSystemErrorsButOnlyWcpLastFailedBatchesWithoutDateOrUseFilter() {
        jdbc.update("DELETE FROM tb_sys_log");
        jdbc.update("DELETE FROM tb_batch_job");
        error(1L, "ERROR", "CLOSED", FROM);
        error(2L, "ERROR", "OPEN", TO.minusNanos(1_000_000));
        error(null, "ERROR", null, FROM.plusHours(1));
        error(1L, "ERROR", "IN_PROGRESS", FROM.minusNanos(1_000_000));
        error(1L, "ERROR", "OPEN", TO);
        error(1L, "START", "OPEN", FROM);
        error(1L, "END", "IN_PROGRESS", FROM);
        batch(1, "failed-old-disabled", "FAIL", "N", FROM.minusYears(1));
        batch(1, "failed-today", "FAIL", "Y", FROM);
        batch(1, "success", "SUCCESS", "Y", FROM);
        batch(1, "not-run", "NONE", "Y", null);
        batch(2, "foreign-failed", "FAIL", "Y", FROM);

        CamelHashMap row = mapper.selectDeveloperSummary(FROM, TO);
        assertThat(row.getLong("todayErrors")).isEqualTo(3);
        assertThat(row.getLong("openErrors")).isEqualTo(3);
        assertThat(row.getLong("failedBatches")).isEqualTo(2);
    }

    @Test
    void returnsNumericZeroForEmptyHistoriesAndJobs() {
        jdbc.update("DELETE FROM tb_sys_log");
        jdbc.update("DELETE FROM tb_batch_job");
        jdbc.update("DELETE FROM tb_sys_log WHERE log_cat_cd = 'ACCESS'");
        CamelHashMap developer = mapper.selectDeveloperSummary(FROM, TO);
        assertThat(developer.getLong("todayErrors")).isZero();
        assertThat(developer.getLong("openErrors")).isZero();
        assertThat(developer.getLong("failedBatches")).isZero();
        assertThat(mapper.selectAdminSummary(FROM, TO).getLong("todayUniqueUsers")).isZero();
    }

    private long account(String suffix, String status, String use, String lock) {
        String id = "dashboard-" + suffix;
        jdbc.update("INSERT INTO tb_user (login_id, user_nm, status_code, use_yn, lock_yn) VALUES (?, '집계 테스트', ?, ?, ?)", id, status, use, lock);
        return jdbc.queryForObject("SELECT user_id FROM tb_user WHERE login_id = ?", Long.class, id);
    }

    private void login(Long id, String type, String result, LocalDateTime time) {
        jdbc.update("INSERT INTO tb_sys_log (log_cat_cd, user_id, log_type_code, result_code, connect_ip, created_at) VALUES ('ACCESS', ?, ?, ?, '127.0.0.1', ?)",
                id, type, result, time);
    }

    private void error(Long sysId, String type, String status, LocalDateTime time) {
        jdbc.update("INSERT INTO tb_sys_log (sys_id, log_cat_cd, log_type_code, process_status_code, created_at) VALUES (?, 'ERR', ?, ?, ?)", sysId, type, status, time);
    }

    private void batch(long sysId, String name, String result, String use, LocalDateTime time) {
        jdbc.update("INSERT INTO tb_batch_job (sys_id, job_name, cron_expr, last_result_code, use_yn, last_run_at) VALUES (?, ?, '0 0 * * *', ?, ?, ?)",
                sysId, name, result, use, time);
    }
}
