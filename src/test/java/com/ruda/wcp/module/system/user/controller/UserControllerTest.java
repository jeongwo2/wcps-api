package com.ruda.wcp.module.system.user.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.AvailabilityResponse;
import com.ruda.wcp.global.security.SecurityConfig;
import com.ruda.wcp.module.system.user.UserErrorCode;
import com.ruda.wcp.module.system.user.dto.response.UserCreateResponse;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse.Item;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse.Reason;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse.ResultType;
import com.ruda.wcp.module.system.user.service.UserService;

@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class UserControllerTest {
    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.ruda.wcp.shared.auth.AdminAccessMapper sessionAccountMapper;
    @org.junit.jupiter.api.BeforeEach
    void activeAccountSession() {
        org.mockito.BDDMockito.given(sessionAccountMapper.sessionVersion(org.mockito.ArgumentMatchers.anyString())).willReturn(0L);
    }


    private static final String URL = "/api/system/users";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    @DisplayName("미인증 요청은 401")
    void unauthenticated() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser
    @DisplayName("관리자가 아니면 서비스의 403 을 공통 응답으로 반환한다")
    void forbidden() throws Exception {
        given(userService.getUsers(any())).willThrow(new BusinessException(CommonErrorCode.FORBIDDEN));

        mockMvc.perform(get(URL))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("COM_403"));
    }

    @Test
    @WithMockUser
    @DisplayName("허용하지 않은 정렬값·잠금 여부는 400")
    void invalidSearch() throws Exception {
        mockMvc.perform(get(URL).param("sort", "login_id;DROP").param("lockYn", "X"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COM_400"));
    }

    @Test
    @WithMockUser
    @DisplayName("로그인 ID 형식이 틀리면 중복 확인을 호출하지 않는다")
    void invalidLoginIdAvailability() throws Exception {
        mockMvc.perform(get(URL + "/login-id-availability").param("loginId", "a<b>"))
                .andExpect(status().isBadRequest());
        verify(userService, never()).isLoginIdAvailable(anyString());
    }

    @Test
    @WithMockUser
    @DisplayName("로그인 ID 사용 가능 여부를 반환한다")
    void loginIdAvailability() throws Exception {
        given(userService.isLoginIdAvailable("new.user")).willReturn(new AvailabilityResponse("new.user", true));

        mockMvc.perform(get(URL + "/login-id-availability").param("loginId", "new.user"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.available").value(true));
    }

    @Test
    @WithMockUser
    @DisplayName("CSRF 토큰 없는 등록은 403")
    void createWithoutCsrf() throws Exception {
        mockMvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content(createBody("new.user", "a@b.com")))
                .andExpect(status().isForbidden());
        verify(userService, never()).createUser(any());
    }

    @Test
    @WithMockUser
    @DisplayName("등록은 201 과 생성 ID·임시 비밀번호를 반환한다")
    void create() throws Exception {
        given(userService.createUser(any())).willReturn(new UserCreateResponse(1000L, "new.user", "Tmp!pass1234"));

        mockMvc.perform(post(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("new.user", "a@b.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.userId").value(1000))
                .andExpect(jsonPath("$.data.temporaryPassword").value("Tmp!pass1234"));
    }

    @Test
    @WithMockUser
    @DisplayName("이메일 형식 오류·로그인 ID 형식 오류는 400 + 필드 오류")
    void createInvalid() throws Exception {
        mockMvc.perform(post(URL).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("x", "not-email")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").isArray());
        verify(userService, never()).createUser(any());
    }

    @Test
    @WithMockUser
    @DisplayName("버전값 없는 수정은 400")
    void updateWithoutVersion() throws Exception {
        mockMvc.perform(put(URL + "/{userId}", 1000).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userNm":"홍길동","externalNo":"TEST-EXT","validTo":"2099-12-31","useYn":"Y","authorGrpIds":[]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    @DisplayName("버전 충돌은 409(USR_003)")
    void updateConflict() throws Exception {
        given(userService.updateUser(eq(1000L), any())).willThrow(new BusinessException(UserErrorCode.VERSION_CONFLICT));

        mockMvc.perform(put(URL + "/{userId}", 1000).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userNm":"홍길동","externalNo":"TEST-EXT","validTo":"2099-12-31","useYn":"Y","authorGrpIds":[],"version":"2026-11-12T10:00:00.123"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("USR_003"));
    }

    @Test
    @WithMockUser
    @DisplayName("잠금 해제는 계정별 결과를 반환한다")
    void unlock() throws Exception {
        given(userService.unlockUsers(any(), anyString())).willReturn(UserUnlockResponse.of(List.of(
                new Item(1L, ResultType.SUCCESS, Reason.UNLOCKED),
                new Item(2L, ResultType.FAILED, Reason.USER_NOT_FOUND))));

        mockMvc.perform(post(URL + "/unlock").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userIds":[1,2],"reason":"본인 확인 후 해제"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.successCount").value(1))
                .andExpect(jsonPath("$.data.failedCount").value(1))
                .andExpect(jsonPath("$.data.results[1].reason").value("USER_NOT_FOUND"));
    }

    @Test
    @WithMockUser
    @DisplayName("잠금 해제 사유가 없으면 400")
    void unlockWithoutReason() throws Exception {
        mockMvc.perform(post(URL + "/unlock").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userIds":[1]}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser
    @DisplayName("엑셀 다운로드는 xlsx 파일로 응답한다")
    void export() throws Exception {
        given(userService.exportUsers(any(), anyString()))
                .willReturn(new ExportFile("users_20261112100000.xlsx", new byte[] {1, 2, 3}));

        mockMvc.perform(post(URL + "/export").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"keyword":"kim","downloadReason":"감사 자료 제출"}
                                """))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().string("Content-Disposition",
                        org.hamcrest.Matchers.containsString("users_20261112100000.xlsx")));
    }

    private static String createBody(String loginId, String email) {
        return """
                {"loginId":"%s","userNm":"홍길동","email":"%s","mobileNo":"010-1234-5678","externalNo":"TEST-EXT","validTo":"2099-12-31","useYn":"Y","authorGrpIds":[10]}
                """.formatted(loginId, email);
    }
}
