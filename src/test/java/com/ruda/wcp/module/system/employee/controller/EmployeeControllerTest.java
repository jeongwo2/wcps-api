package com.ruda.wcp.module.system.employee.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.security.SecurityConfig;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeExportRequest;
import com.ruda.wcp.module.system.employee.dto.request.EmployeeSearchRequest;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.module.system.employee.service.EmployeeService;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.employee.controller.EmployeeControllerTest
 * 프로그램 목적: 사원 API의 인증·권한·요청 검증이 HTTP 응답에 반영되는지 확인한다.
 * 주요 기능 : 1) 401 인증 확인  2) 403 관리자 권한 확인  3) 400 입력 검증 확인
 * 코딩 순서 : 보안 설정과 MockMvc 구성 → 실패 조건별 요청 → 응답 상태·코드 확인
 * 변경이력
 * 2026.11.18  WCPS    사원관리 API 보안·입력 검증 테스트 추가
 * ============================================================================
 */
@WebMvcTest(EmployeeController.class)
@Import(SecurityConfig.class)
class EmployeeControllerTest {
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.ruda.wcp.shared.auth.AdminAccessMapper sessionAccountMapper;
    @org.junit.jupiter.api.BeforeEach
    void activeAccountSession() {
        org.mockito.BDDMockito.given(sessionAccountMapper.sessionVersion(org.mockito.ArgumentMatchers.anyString())).willReturn(0L);
    }


    private static final String URL = "/api/system/employees";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmployeeService employeeService;

    @Test
    @DisplayName("미인증 사원 목록 요청은 401")
    void unauthenticated() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("관리자 권한이 없으면 403")
    void forbidden() throws Exception {
        given(employeeService.getEmployees(any(EmployeeSearchRequest.class), anyString()))
                .willThrow(new BusinessException(CommonErrorCode.FORBIDDEN));

        mockMvc.perform(get(URL))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("COM_403"));
    }

    @Test
    @WithMockUser
    @DisplayName("허용하지 않은 재직 상태 검색값은 400")
    void invalidSearch() throws Exception {
        mockMvc.perform(get(URL).param("statusCode", "INVALID"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COM_400"));
    }

    @Test
    @WithMockUser
    @DisplayName("내선번호는 숫자 2~10자리만 허용한다")
    void invalidExtensionNumber() throws Exception {
        mockMvc.perform(post(URL)
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "employeeNo": "EMP-001",
                          "employeeNm": "홍길동",
                          "deptId": 1,
                          "statusCode": "ACTIVE",
                          "extensionNo": "12345678901"
                        }
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COM_400"));
    }

    @Test
    @DisplayName("미인증 사원 엑셀 다운로드 요청은 401")
    void unauthenticatedExport() throws Exception {
        mockMvc.perform(post(URL + "/export")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"downloadReason\":\"인사 현황 보고\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("엑셀 다운로드 사유가 없으면 400")
    void invalidExport() throws Exception {
        mockMvc.perform(post(URL + "/export")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"downloadReason\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COM_400"));
    }

    @Test
    @WithMockUser
    @DisplayName("엑셀 다운로드는 XLSX 파일 응답을 반환한다")
    void exportEmployees() throws Exception {
        byte[] content = { 1, 2, 3 };
        given(employeeService.exportEmployees(any(EmployeeExportRequest.class), anyString()))
                .willReturn(new ExportFile("employees_test.xlsx", content));

        MvcResult result = mockMvc.perform(post(URL + "/export")
                .with(SecurityMockMvcRequestPostProcessors.csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"downloadReason\":\"인사 현황 보고\"}"))
                .andExpect(status().isOk())
                .andReturn();

        assertThat(result.getResponse().getContentType())
                .isEqualTo("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        assertThat(result.getResponse().getHeader("Content-Disposition")).contains("attachment");
        assertThat(result.getResponse().getContentAsByteArray()).containsExactly(content);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 데이터 흐름 : MockMvc 요청 → Spring Security·Controller 검증 → 공통 오류 응답 확인.
 * - 개선 포인트 : 실제 DB·개인정보 감사 이력은 EmployeeMapperTest와 EmployeeServiceTest에서 검증한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) MockMvc : 실제 서버 포트를 열지 않고 Spring MVC 요청과 응답을 테스트한다.
 * 2) @WithMockUser : 테스트 요청에 인증 사용자를 설정해 인가 조건을 분리 검증한다.
 * ============================================================================
 */
