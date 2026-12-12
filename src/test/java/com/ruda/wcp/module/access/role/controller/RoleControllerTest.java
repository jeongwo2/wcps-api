package com.ruda.wcp.module.access.role.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ruda.wcp.global.security.SecurityConfig;
import com.ruda.wcp.module.access.role.dto.response.RoleResponse;
import com.ruda.wcp.module.access.role.service.RoleService;

@WebMvcTest(RoleController.class)
@Import(SecurityConfig.class)
class RoleControllerTest {
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.ruda.wcp.shared.auth.AdminAccessMapper sessionAccountMapper;
    @org.junit.jupiter.api.BeforeEach
    void activeAccountSession() {
        org.mockito.BDDMockito.given(sessionAccountMapper.sessionVersion(org.mockito.ArgumentMatchers.anyString())).willReturn(0L);
    }


    private static final String URL = "/api/access/roles";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RoleService roleService;

    @Test
    @DisplayName("미인증 권한그룹 요청은 401")
    void unauthenticated() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("목록은 화면에 필요한 권한그룹 필드를 반환한다")
    void listRoles() throws Exception {
        given(roleService.getRoles(any())).willReturn(List.of(
                new RoleResponse(1L, "SYS_ADMIN", "최고관리자", "전체 관리", "ALL", "Y")));

        mockMvc.perform(get(URL).param("keyword", "SYSTEM"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].authorGrpCode").value("SYS_ADMIN"))
                .andExpect(jsonPath("$.data[0].dataScopeCode").value("ALL"));
    }

    @Test
    @WithMockUser
    @DisplayName("메뉴 권한 저장 요청은 CSRF 검증 후 서비스로 전달한다")
    void saveMenuPermissions() throws Exception {
        mockMvc.perform(put(URL + "/{authorGrpId}/menu-permissions", 1)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dataScopeCode": "DEPT",
                                  "menuPermissions": [{
                                    "menuId": 10,
                                    "inquireYn": "Y",
                                    "createYn": "N",
                                    "updateYn": "Y",
                                    "deleteYn": "N",
                                    "exportYn": "Y"
                                  }]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        org.mockito.Mockito.verify(roleService)
                .saveMenuPermissions(eq(1L), any());
    }

    @Test
    @WithMockUser
    @DisplayName("범위 코드와 메뉴 권한 플래그가 잘못되면 저장하지 않는다")
    void invalidMenuPermissionRequest() throws Exception {
        mockMvc.perform(put(URL + "/{authorGrpId}/menu-permissions", 1)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dataScopeCode":"ROOT","menuPermissions":[]}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COM_400"));
    }
}
