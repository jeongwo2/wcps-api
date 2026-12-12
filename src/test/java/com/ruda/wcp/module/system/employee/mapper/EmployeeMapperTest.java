package com.ruda.wcp.module.system.employee.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeExportRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeSearchRequest;
import com.ruda.wcp.module.system.employee.model.Employee;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EmployeeMapperTest {

    @Autowired
    private EmployeeMapper employeeMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Long deptId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update(
                "INSERT INTO tb_dept (dept_code, dept_nm, use_yn) VALUES ('D999000001', '사원 테스트부', 'Y')");
        deptId = jdbcTemplate.queryForObject(
                "SELECT dept_id FROM tb_dept WHERE dept_code = 'D999000001'", Long.class);
    }

    @Test
    @DisplayName("등록 후 검색·상세 조회에서 인사카드번호는 목록에서 제외된다")
    void insertAndSelect() {
        Employee employee = newEmployee("EMP-001", "홍길동");
        employeeMapper.insertEmployee(employee);

        assertThat(employee.getEmployeeId()).isNotNull();
        assertThat(employeeMapper.countEmployeeNo("EMP-001", null)).isEqualTo(1);
        assertThat(employeeMapper.countEmployeeCardNo("CARD-001", null)).isEqualTo(1);

        EmployeeSearchRequest condition = new EmployeeSearchRequest();
        condition.setKeyword("홍길동");
        assertThat(employeeMapper.countEmployees(condition)).isEqualTo(1);
        assertThat(employeeMapper.selectEmployees(condition))
                .singleElement()
                .satisfies(row -> {
                    assertThat(row.getString("employeeNo")).isEqualTo("EMP-001");
                    assertThat(row.getString("deptNm")).isEqualTo("사원 테스트부");
                    assertThat(row.getString("extensionNo")).isEqualTo("1234");
                    assertThat(row.getLocalDateTime("updatedAt")).isNotNull();
                    assertThat(row.containsKey("employeeCardNo")).isFalse();
                });
        var detail = employeeMapper.selectEmployee(employee.getEmployeeId()).orElseThrow();
        assertThat(detail.getString("employeeCardNo")).isEqualTo("CARD-001");
        assertThat(detail.getString("extensionNo")).isEqualTo("1234");
    }

    @Test
    @DisplayName("엑셀 조회는 검색 조건을 적용하고 인사카드번호를 제외한다")
    void selectEmployeeExportList() {
        employeeMapper.insertEmployee(newEmployee("EMP-EXPORT", "내보내기 대상"));
        EmployeeExportRequest condition = new EmployeeExportRequest();
        condition.setKeyword("EMP-EXPORT");

        assertThat(employeeMapper.selectEmployeeExportList(condition))
                .singleElement()
                .satisfies(row -> {
                    assertThat(row.getString("employeeNo")).isEqualTo("EMP-EXPORT");
                    assertThat(row.getString("email")).isEqualTo("employee@example.com");
                    assertThat(row.getString("mobileNo")).isEqualTo("010-1234-5678");
                    assertThat(row.containsKey("employeeCardNo")).isFalse();
                });
    }

    @Test
    @DisplayName("버전이 일치할 때 수정되고 논리 삭제 후 기본 목록에서는 제외된다")
    void updateAndSoftDelete() {
        Employee employee = newEmployee("EMP-002", "수정 전");
        employeeMapper.insertEmployee(employee);
        LocalDateTime version = employeeMapper.selectEmployeeVersion(employee.getEmployeeId());

        Employee change = newEmployee("EMP-002", "수정 후");
        change.setEmployeeId(employee.getEmployeeId());
        change.markUpdatedBy("editor");
        assertThat(employeeMapper.updateEmployee(change, version.minusSeconds(1))).isZero();
        assertThat(employeeMapper.updateEmployee(change, version)).isEqualTo(1);

        LocalDateTime updatedVersion = employeeMapper.selectEmployeeVersion(employee.getEmployeeId());
        assertThat(updatedVersion).isNotEqualTo(version);
        assertThat(employeeMapper.selectEmployee(employee.getEmployeeId()).orElseThrow()
                .getString("extensionNo")).isEqualTo("1234");
        assertThat(employeeMapper.softDeleteEmployee(employee.getEmployeeId(), version, "editor")).isZero();
        assertThat(employeeMapper.softDeleteEmployee(employee.getEmployeeId(), updatedVersion, "editor")).isEqualTo(1);

        EmployeeSearchRequest active = new EmployeeSearchRequest();
        active.setDeptId(deptId); // 기본 예제 사원(직원 연결 사용자)과 섞이지 않도록 이 테스트의 부서로 한정한다
        assertThat(employeeMapper.countEmployees(active)).isZero();
        active.setUseYn("N");
        assertThat(employeeMapper.countEmployees(active)).isEqualTo(1);
    }

    private Employee newEmployee(String employeeNo, String employeeNm) {
        Employee employee = new Employee();
        employee.setEmployeeNo(employeeNo);
        employee.setEmployeeCardNo("CARD-001");
        employee.setEmployeeNm(employeeNm);
        employee.setDeptId(deptId);
        employee.setPositionCode("대리");
        employee.setDutyCode("팀장");
        employee.setStatusCode("ACTIVE");
        employee.setEmail("employee@example.com");
        employee.setMobileNo("010-1234-5678");
        employee.setExtensionNo("1234");
        employee.markCreatedBy("tester");
        return employee;
    }
}
