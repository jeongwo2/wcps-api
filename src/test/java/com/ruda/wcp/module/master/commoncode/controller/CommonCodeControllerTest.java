package com.ruda.wcp.module.master.commoncode.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.logging.TraceIdFilter;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.security.SecurityConfig;
import com.ruda.wcp.module.master.commoncode.CommonCodeErrorCode;
import com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupSearchRequest;
import com.ruda.wcp.module.master.commoncode.dto.response.CodeGroupResponse;
import com.ruda.wcp.module.master.commoncode.service.CommonCodeService;

/**
 * Controller + 보안 정책 + 전역 예외 처리 검증 (Service 는 Mock).
 */
@WebMvcTest(CommonCodeController.class)
@Import(SecurityConfig.class)
class CommonCodeControllerTest {
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.ruda.wcp.shared.auth.AdminAccessMapper sessionAccountMapper;
    @org.junit.jupiter.api.BeforeEach
    void activeAccountSession() {
        org.mockito.BDDMockito.given(sessionAccountMapper.sessionVersion(org.mockito.ArgumentMatchers.anyString())).willReturn(0L);
    }


    private static final String URL = "/api/master/code-groups";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommonCodeService commonCodeService;

    @Test
    @DisplayName("미인증 요청은 401")
    void unauthenticated() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(TraceIdFilter.RESPONSE_HEADER));
    }

    @Test
    @WithMockUser
    @DisplayName("목록 조회는 공통 응답 형식과 traceId 를 반환한다")
    void getList() throws Exception {
        CodeGroupSearchRequest condition = new CodeGroupSearchRequest();
        CodeGroupResponse item = new CodeGroupResponse(1L, "USE_YN", "사용 여부", null, "Y", "SYSTEM", null);
        given(commonCodeService.getCodeGroups(any()))
                .willReturn(PageResponse.of(List.of(item), 1, condition));

        mockMvc.perform(get(URL).param("keyword", "USE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.content[0].codeGrpCode").value("USE_YN"))
                .andExpect(jsonPath("$.data.totalCount").value(1))
                .andExpect(jsonPath("$.traceId").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    @WithMockUser
    @DisplayName("허용되지 않은 정렬값·페이지 크기는 400")
    void invalidSearchCondition() throws Exception {
        mockMvc.perform(get(URL).param("sort", "code_grp_id;DROP").param("size", "1000"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COM_400"));
    }

    @Test
    @WithMockUser
    @DisplayName("경로의 코드그룹 PK 가 양수가 아니면 400, 숫자가 아니면 400")
    void invalidPathVariable() throws Exception {
        mockMvc.perform(get(URL + "/{id}", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("codeGrpId"));
        mockMvc.perform(get(URL + "/{id}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COM_400"));
    }

    @Test
    @WithMockUser
    @DisplayName("업무 오류는 ErrorCode 의 상태·코드로 응답하고 내부 정보는 노출하지 않는다")
    void businessError() throws Exception {
        given(commonCodeService.getCodeGroup(999L))
                .willThrow(new BusinessException(CommonCodeErrorCode.CODE_GROUP_NOT_FOUND));

        mockMvc.perform(get(URL + "/{id}", 999))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CMC_001"))
                .andExpect(jsonPath("$.message").value("공통코드 그룹을 찾을 수 없습니다."));
    }

    @Test
    @WithMockUser
    @DisplayName("공통 검증 @YesNo: Y/N 외 값은 400")
    void invalidYesNo() throws Exception {
        mockMvc.perform(get(URL).param("useYn", "X"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("useYn"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("Y 또는 N 만 입력할 수 있습니다."));
    }

    @Test
    @WithMockUser
    @DisplayName("DB 제약 위반(동시 삭제 등)은 409, 제약조건명·SQL 은 노출하지 않는다")
    void dataIntegrityViolation() throws Exception {
        willThrow(new DataIntegrityViolationException("FK_TB_CM_CODE_GRP violated: SELECT ..."))
                .given(commonCodeService).deleteCodeGroup(2L);

        mockMvc.perform(delete(URL + "/{id}", 2).with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("COM_409"))
                .andExpect(content().string(not(containsString("FK_TB_CM_CODE_GRP"))));
    }

    @Test
    @WithMockUser
    @DisplayName("등록 요청에 CSRF 토큰이 없으면 403")
    void createWithoutCsrf() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    @DisplayName("등록 요청 검증 실패 시 400 과 필드 오류(입력값 미포함)")
    void createInvalid() throws Exception {
        String body = """
                {"codeGrpCode":"bad code!","codeGrpNm":"","useYn":"X"}
                """;
        mockMvc.perform(post(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COM_400"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(3))
                .andExpect(jsonPath("$.fieldErrors[?(@.field == 'codeGrpCode')]").exists())
                .andExpect(jsonPath("$.fieldErrors[0].rejectedValue").doesNotExist());
    }

    @Test
    @WithMockUser
    @DisplayName("정상 등록은 201")
    void create() throws Exception {
        given(commonCodeService.createCodeGroup(any()))
                .willReturn(new CodeGroupResponse(10L, "NEW_GRP", "신규", null, "Y", "user", null));

        mockMvc.perform(post(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(validBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.codeGrpId").value(10))
                .andExpect(jsonPath("$.data.codeGrpCode").value("NEW_GRP"));
    }

    private static String validBody() {
        return """
                {"codeGrpCode":"NEW_GRP","codeGrpNm":"신규","useYn":"Y"}
                """;
    }
}
