package com.ruda.wcp.module.system.employee.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.employee.EmployeeErrorCode;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeCreateRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeExportRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeUpdateRequest;
import com.ruda.wcp.module.system.employee.mapper.EmployeeMapper;
import com.ruda.wcp.module.system.employee.model.Employee;
import com.ruda.wcp.module.system.organization.mapper.DepartmentMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.log.LogRecorder;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeMapper employeeMapper;
    @Mock
    private DepartmentMapper departmentMapper;
    @Mock
    private AdministratorChecker administratorChecker;
    @Mock
    private LogRecorder logRecorder;
    @InjectMocks
    private EmployeeService employeeService;

    private LocalDateTime version;

    @BeforeEach
    void setUp() {
        version = LocalDateTime.of(2026, 11, 17, 10, 0);
    }

    @Test
    @DisplayName("신규 사원을 저장하고 개인정보 접근 이력을 기록한다")
    void createEmployee() {
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        given(employeeMapper.countEmployeeNo("EMP-001", null)).willReturn(0);
        given(employeeMapper.countEmployeeCardNo("CARD-001", null)).willReturn(0);
        given(departmentMapper.countActiveDepartment(1L)).willReturn(1);
        doAnswer(invocation -> {
            ((Employee) invocation.getArgument(0)).setEmployeeId(20L);
            return 1;
        }).when(employeeMapper).insertEmployee(any(Employee.class));
        given(employeeMapper.selectEmployeeVersion(20L)).willReturn(version);

        var saved = employeeService.createEmployee(request(), "127.0.0.1");

        assertThat(saved.id()).isEqualTo(20L);
        assertThat(saved.version()).isEqualTo(version);
        verify(logRecorder).recordPersonalDataAccess(
                "admin", "EMPLOYEE", "20", "CREATE", "사원정보 등록", "127.0.0.1");
    }

    @Test
    @DisplayName("중복 사번은 등록을 중단한다")
    void duplicateEmployeeNumber() {
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        given(employeeMapper.countEmployeeNo("EMP-001", null)).willReturn(1);

        assertThatThrownBy(() -> employeeService.createEmployee(request(), "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(error -> ((BusinessException) error).getErrorCode())
                .isEqualTo(EmployeeErrorCode.EMPLOYEE_NO_DUPLICATED);
    }

    @Test
    @DisplayName("상세 조회 버전이 지난 수정 요청은 충돌로 거부한다")
    void updateWithStaleVersion() {
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        given(employeeMapper.selectEmployee(20L))
                .willReturn(Optional.of(new CamelHashMap().set("updatedAt", version)));
        EmployeeUpdateRequest request = new EmployeeUpdateRequest();
        request.setVersion(version.minusSeconds(1));

        assertThatThrownBy(() -> employeeService.updateEmployee(20L, request, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(error -> ((BusinessException) error).getErrorCode())
                .isEqualTo(EmployeeErrorCode.VERSION_CONFLICT);
    }

    @Test
    @DisplayName("엑셀 다운로드는 개인정보를 마스킹하고 접근 이력을 기록한다")
    void exportEmployees() throws Exception {
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        EmployeeExportRequest request = new EmployeeExportRequest();
        request.setDownloadReason("인사 현황 보고");
        given(employeeMapper.countEmployees(request)).willReturn(1L);
        CamelHashMap row = new CamelHashMap()
                .set("employeeNo", "EMP-001")
                .set("employeeNm", "홍길동")
                .set("deptNm", "개발팀")
                .set("positionNm", "대리")
                .set("dutyNm", "팀장")
                .set("statusCode", "ACTIVE")
                .set("email", "employee@example.com")
                .set("mobileNo", "010-1234-5678")
                .set("useYn", "Y")
                .set("updatedAt", version);
        given(employeeMapper.selectEmployeeExportList(request)).willReturn(List.of(row));

        var file = employeeService.exportEmployees(request, "127.0.0.1");

        verify(logRecorder).recordPersonalDataAccess(
                "admin", "EMPLOYEE", "LIST", "EXPORT",
                "[사원 엑셀 다운로드] 1건 - 인사 현황 보고", "127.0.0.1");
        assertThat(file.fileName()).startsWith("employees_").endsWith(".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file.content()))) {
            var data = workbook.getSheetAt(0).getRow(1);
            assertThat(data.getCell(0).getStringCellValue()).isEqualTo("EMP-001");
            assertThat(data.getCell(1).getStringCellValue()).isNotEqualTo("홍길동");
            assertThat(data.getCell(6).getStringCellValue()).isNotEqualTo("employee@example.com");
            assertThat(data.getCell(7).getStringCellValue()).isNotEqualTo("010-1234-5678");
        }
    }

    @Test
    @DisplayName("다운로드 건수 제한을 넘으면 목록 조회와 이력 기록 없이 거부한다")
    void exportEmployeesRejectsTooManyRows() {
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        EmployeeExportRequest request = new EmployeeExportRequest();
        request.setDownloadReason("인사 현황 보고");
        given(employeeMapper.countEmployees(request)).willReturn((long) EmployeeService.EXPORT_MAX_ROWS + 1);

        assertThatThrownBy(() -> employeeService.exportEmployees(request, "127.0.0.1"))
                .isInstanceOf(BusinessException.class)
                .extracting(error -> ((BusinessException) error).getErrorCode())
                .isEqualTo(EmployeeErrorCode.EXPORT_LIMIT_EXCEEDED);
        verify(employeeMapper, never()).selectEmployeeExportList(any());
        verify(logRecorder, never()).recordPersonalDataAccess(any(), any(), any(), any(), any(), any());
    }

    private EmployeeCreateRequest request() {
        EmployeeCreateRequest request = new EmployeeCreateRequest();
        request.setEmployeeNo("EMP-001");
        request.setEmployeeCardNo("CARD-001");
        request.setEmployeeNm("홍길동");
        request.setDeptId(1L);
        request.setPositionCode("대리");
        request.setDutyCode("팀장");
        request.setStatusCode("ACTIVE");
        request.setEmail("employee@example.com");
        request.setMobileNo("010-1234-5678");
        return request;
    }
}
