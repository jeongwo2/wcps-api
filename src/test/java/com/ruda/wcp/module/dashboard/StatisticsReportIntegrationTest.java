package com.ruda.wcp.module.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.module.adminportal.dashboard.dto.StatisticsReport.Search;
import com.ruda.wcp.module.adminportal.dashboard.service.StatisticsReportService;

/** 실제 SQL·인가·기간 경계·공휴일·중복제거·xlsx 구조를 함께 검사한다. */
@SpringBootTest @AutoConfigureMockMvc @Transactional
class StatisticsReportIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired StatisticsReportService service;
    private static final String URL = "/api/admin/statistics/report";

    @Test void requiresRealAdministratorAndValidRange() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get(URL).with(user("forged").roles("SYS_ADMIN"))).andExpect(status().isForbidden());
        for (String[] dates : new String[][] {{"2026-11-02", "2026-11-01"}, {"2026-01-01", "2026-11-01"}, {"2026-02-30", "2026-03-01"}})
            mvc.perform(get(URL).with(user("admin")).param("from", dates[0]).param("to", dates[1])).andExpect(status().isBadRequest());
        mvc.perform(get(URL).with(user("admin")).param("departmentId", "999999999")).andExpect(status().isBadRequest());
    }

    @Test void returnsZeroFilledDaysPreviousEqualPeriodAndActualHoliday() throws Exception {
        jdbc.update("DELETE FROM tb_sys_log WHERE log_cat_cd='ACCESS'");
        jdbc.update("INSERT INTO tb_sys_log(log_cat_cd,user_id,log_type_code,result_code,connect_ip,created_at) SELECT 'ACCESS',user_id,'LOGIN','SUCCESS','127.0.0.1','2026-11-16 00:00:00' FROM tb_user WHERE login_id='admin'");
        jdbc.update("INSERT INTO tb_sys_log(log_cat_cd,user_id,log_type_code,result_code,connect_ip,created_at) SELECT 'ACCESS',user_id,'LOGIN','SUCCESS','127.0.0.1','2026-11-16 23:59:59.999' FROM tb_user WHERE login_id='admin'");
        jdbc.update("INSERT INTO tb_sys_log(log_cat_cd,user_id,log_type_code,result_code,connect_ip,created_at) SELECT 'ACCESS',user_id,'LOGOUT','SUCCESS','127.0.0.1','2026-11-16 12:00:00' FROM tb_user WHERE login_id='admin'");
        jdbc.update("INSERT INTO tb_sys_log(log_cat_cd,user_id,log_type_code,result_code,connect_ip,created_at) SELECT 'ACCESS',user_id,'LOGIN','SUCCESS','127.0.0.1','2026-11-17 00:00:00' FROM tb_user WHERE login_id='admin'");
        jdbc.update("INSERT INTO tb_biz_calendar(sys_id,cal_type_code,cal_nm,start_date,end_date) VALUES(1,'TEMPORARY_HOLIDAY','test holiday','2026-11-16','2026-11-16')");
        mvc.perform(get(URL).with(user("admin")).param("from", "2026-11-15").param("to", "2026-11-16"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.days.length()").value(2))
                .andExpect(jsonPath("$.data.previousFrom").value("2026-11-13"))
                .andExpect(jsonPath("$.data.previousTo").value("2026-11-14"))
                .andExpect(jsonPath("$.data.days[0].visitors").value(0))
                .andExpect(jsonPath("$.data.days[0].workday").value(false))
                .andExpect(jsonPath("$.data.days[1].workday").value(false))
                .andExpect(jsonPath("$.data.days[1].visitors").value(1))
                .andExpect(jsonPath("$.data.days[1].logins").value(2));
    }

    @Test void appliesOrganizationFilterAndExportsRealWorkbook() throws Exception {
        var response = mvc.perform(get(URL).with(user("admin")).param("from", "2026-11-01").param("to", "2026-11-02"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(response).doesNotContain("password", "receiver_addr", "employee_no");
        long dept = jdbc.queryForObject("SELECT MIN(dept_id) FROM tb_dept WHERE use_yn='Y'", Long.class);
        mvc.perform(get(URL).with(user("admin")).param("from", "2026-11-01").param("to", "2026-11-02").param("departmentId", String.valueOf(dept)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.departmentId").value(dept));
        byte[] bytes = mvc.perform(get(URL + "/export").with(user("admin")).param("from", "2026-11-01").param("to", "2026-11-02"))
                .andExpect(status().isOk()).andExpect(header().string("Content-Type", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andReturn().getResponse().getContentAsByteArray();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertThat(workbook.getSheetAt(0).getLastRowNum()).isEqualTo(4);
            assertThat(workbook.getSheetAt(0).getRow(0).getCell(0).getStringCellValue()).isEqualTo("기준일자");
        }
    }
}
