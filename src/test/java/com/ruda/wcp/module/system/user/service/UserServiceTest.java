package com.ruda.wcp.module.system.user.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.user.UserErrorCode;
import com.ruda.wcp.module.system.user.dto.request.UserCreateRequest;
import com.ruda.wcp.module.system.user.dto.request.UserExportRequest;
import com.ruda.wcp.module.system.user.dto.request.UserUnlockRequest;
import com.ruda.wcp.module.system.user.dto.request.UserUpdateRequest;
import com.ruda.wcp.module.system.user.dto.response.UserCreateResponse;
import com.ruda.wcp.global.response.ExportFile;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse.Reason;
import com.ruda.wcp.module.system.user.dto.response.UserUnlockResponse.ResultType;
import com.ruda.wcp.module.system.user.mapper.UserMapper;
import com.ruda.wcp.module.system.user.model.User;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.history.HistoryRecorder;
import com.ruda.wcp.shared.log.LogRecorder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String ADMIN = "admin";
    private static final String CLIENT_IP = "127.0.0.1";
    private static final LocalDateTime VERSION = LocalDateTime.of(2026, 11, 12, 10, 0, 0, 123_000_000);

    @Mock
    private UserMapper userMapper;

    @Mock
    private AdministratorChecker administratorChecker;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private LogRecorder logRecorder;

    @Mock
    private HistoryRecorder historyRecorder;

    @Mock
    private com.ruda.wcp.module.system.organization.mapper.DepartmentMapper departmentMapper;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("관리자가 아니면 등록하지 않는다")
    void createRejectsNonAdmin() {
        given(administratorChecker.requireAdministrator()).willThrow(new BusinessException(CommonErrorCode.FORBIDDEN));

        assertThatThrownBy(() -> userService.createUser(createRequest(List.of(10L))))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(CommonErrorCode.FORBIDDEN);
        verify(userMapper, never()).insertUser(any());
    }

    @Test
    @DisplayName("등록 시 로그인 ID 를 다시 검사해 중복이면 409")
    void createRejectsDuplicateLoginId() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        given(userMapper.countLoginId("new.user")).willReturn(1);

        assertThatThrownBy(() -> userService.createUser(createRequest(List.of(10L))))
                .extracting("errorCode")
                .isEqualTo(UserErrorCode.LOGIN_ID_DUPLICATED);
        verify(userMapper, never()).insertUser(any());
    }

    @Test
    @DisplayName("사용 중이 아닌 권한그룹이 섞이면 등록하지 않는다")
    void createRejectsInactiveRole() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        given(userMapper.countActiveRoles(List.of(10L, 11L))).willReturn(1);

        assertThatThrownBy(() -> userService.createUser(createRequest(List.of(10L, 11L))))
                .extracting("errorCode")
                .isEqualTo(UserErrorCode.ROLE_NOT_AVAILABLE);
    }

    @Test
    @DisplayName("등록은 임시 비밀번호를 BCrypt 해시로만 저장하고 평문은 응답으로 1회 반환한다")
    void createStoresHashOnly() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        given(userMapper.countActiveRoles(List.of(10L))).willReturn(1);
        given(passwordEncoder.encode(anyString())).willReturn("{bcrypt-hash}");

        UserCreateResponse response = userService.createUser(createRequest(List.of(10L)));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insertUser(captor.capture());
        assertThat(captor.getValue().getPasswordHash()).isEqualTo("{bcrypt-hash}");
        assertThat(captor.getValue().getCreatedBy()).isEqualTo(ADMIN);
        assertThat(response.temporaryPassword()).hasSize(12).isNotEqualTo("{bcrypt-hash}");
        assertThat(response.toString()).doesNotContain(response.temporaryPassword());
        verify(userMapper).insertUserAuthors(any(), eq(List.of(10L)), eq(ADMIN));
    }

    @Test
    @DisplayName("버전값이 다르면(다른 사용자가 먼저 수정) 409 이고 권한을 바꾸지 않는다")
    void updateVersionConflict() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        given(userMapper.selectUserDetail(1000L)).willReturn(Optional.of(user(1000L, "target")));
        given(userMapper.updateUser(any(), eq(VERSION))).willReturn(0);

        assertThatThrownBy(() -> userService.updateUser(1000L, updateRequest(List.of())))
                .extracting("errorCode")
                .isEqualTo(UserErrorCode.VERSION_CONFLICT);
        verify(userMapper, never()).deleteUserAuthors(any(), any());
    }

    @Test
    @DisplayName("수정은 추가·회수된 권한만 반영하고 새 버전값을 반환한다")
    void updateSyncsRoles() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        given(userMapper.selectUserDetail(1000L)).willReturn(Optional.of(user(1000L, "target")));
        given(userMapper.countActiveRoles(List.of(10L, 12L))).willReturn(2);
        given(userMapper.updateUser(any(), eq(VERSION))).willReturn(1);
        given(userMapper.selectUserAuthorGrpIds(1000L)).willReturn(List.of(10L, 11L));
        LocalDateTime newVersion = VERSION.plusSeconds(1);
        given(userMapper.selectUserVersion(1000L)).willReturn(newVersion);

        assertThat(userService.updateUser(1000L, updateRequest(List.of(10L, 12L))).version()).isEqualTo(newVersion);
        verify(userMapper).deleteUserAuthors(1000L, List.of(11L));
        verify(userMapper).insertUserAuthors(1000L, List.of(12L), ADMIN);
    }

    @Test
    @DisplayName("본인 계정에서 관리자 권한이 사라지는 수정은 USR_007 로 롤백한다")
    void updatePreventsSelfLockout() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        given(userMapper.selectUserDetail(1L)).willReturn(Optional.of(user(1L, ADMIN)));
        given(userMapper.updateUser(any(), eq(VERSION))).willReturn(1);
        given(userMapper.selectUserAuthorGrpIds(1L)).willReturn(List.of(1L));
        given(administratorChecker.isAdministrator(ADMIN)).willReturn(false);

        assertThatThrownBy(() -> userService.updateUser(1L, updateRequest(List.of())))
                .extracting("errorCode")
                .isEqualTo(UserErrorCode.SELF_LOCKOUT);
    }

    @Test
    @DisplayName("잠금 해제는 계정별로 성공·제외·실패를 나누고 사유를 이력에 남긴다")
    void unlockClassifiesEachAccount() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        given(userMapper.selectUnlockTargets(List.of(1L, 2L, 3L))).willReturn(List.of(
                lockRow(1L, "Y"), lockRow(2L, "N")));
        given(userMapper.unlockUser(1L, "LOCKED", "ACTIVE", ADMIN)).willReturn(1);

        UserUnlockResponse response = userService.unlockUsers(unlockRequest(1L, 2L, 3L), CLIENT_IP);

        assertThat(response.successCount()).isEqualTo(1);
        assertThat(response.skippedCount()).isEqualTo(1);
        assertThat(response.failedCount()).isEqualTo(1);
        assertThat(response.results())
                .extracting(UserUnlockResponse.Item::result, UserUnlockResponse.Item::reason)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple(ResultType.SUCCESS, Reason.UNLOCKED),
                        org.assertj.core.groups.Tuple.tuple(ResultType.SKIPPED, Reason.NOT_LOCKED),
                        org.assertj.core.groups.Tuple.tuple(ResultType.FAILED, Reason.USER_NOT_FOUND));
        verify(userMapper, never()).unlockUser(eq(2L), any(), any(), any());

        // 이력은 실제 해제된 계정(1번)만 1행: 대상 USER/1, 행위 UNLOCK, 사유 포함
        verify(logRecorder).recordPersonalDataAccess(eq(ADMIN), eq("USER"), eq("1"), eq("UNLOCK"),
                org.mockito.ArgumentMatchers.startsWith("[계정 잠금 해제] "), eq(CLIENT_IP));
        verify(logRecorder, org.mockito.Mockito.times(1))
                .recordPersonalDataAccess(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("잠금 해제 대상 ID 가 중복되면 400")
    void unlockRejectsDuplicateIds() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);

        assertThatThrownBy(() -> userService.unlockUsers(unlockRequest(1L, 1L), CLIENT_IP))
                .extracting("errorCode")
                .isEqualTo(CommonErrorCode.INVALID_INPUT);
    }

    @Test
    @DisplayName("엑셀 건수가 제한을 넘으면 조회·이력 기록 없이 거부한다")
    void exportRejectsTooManyRows() {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        UserExportRequest request = exportRequest();
        given(userMapper.countUserList(request)).willReturn((long) UserService.EXPORT_MAX_ROWS + 1);

        assertThatThrownBy(() -> userService.exportUsers(request, CLIENT_IP))
                .extracting("errorCode")
                .isEqualTo(UserErrorCode.EXPORT_LIMIT_EXCEEDED);
        verify(userMapper, never()).selectUserExportList(any());
        verify(logRecorder, never()).recordPersonalDataAccess(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("엑셀은 성명·이메일·휴대전화를 마스킹하고 다운로드 이력을 남긴다")
    void exportMasksPersonalData() throws Exception {
        given(administratorChecker.requireAdministrator()).willReturn(ADMIN);
        UserExportRequest request = exportRequest();
        given(userMapper.countUserList(request)).willReturn(1L);
        CamelHashMap row = user(1000L, "hong.gd");
        row.put("email", "hong@example.com");
        row.put("mobile_no", "010-1234-5678");
        given(userMapper.selectUserExportList(request)).willReturn(List.of(row));
        ExportFile file = userService.exportUsers(request, CLIENT_IP);

        verify(logRecorder).recordPersonalDataAccess(eq(ADMIN), eq("USER"), eq("LIST"), eq("EXPORT"),
                org.mockito.ArgumentMatchers.startsWith("[사용자 엑셀 다운로드] 1건"), eq(CLIENT_IP));

        assertThat(file.fileName()).startsWith("users_").endsWith(".xlsx");
        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(file.content()))) {
            Row data = workbook.getSheetAt(0).getRow(1);
            assertThat(data.getCell(0).getStringCellValue()).isEqualTo("hong.gd");
            assertThat(data.getCell(1).getStringCellValue()).isNotEqualTo("홍길동");
            assertThat(data.getCell(5).getStringCellValue()).isNotEqualTo("hong@example.com");
            assertThat(data.getCell(6).getStringCellValue()).isNotEqualTo("010-1234-5678");
        }
    }

    private static UserCreateRequest createRequest(List<Long> roleIds) {
        UserCreateRequest request = new UserCreateRequest();
        request.setLoginId("new.user");
        request.setExternalNo("TEST-EXT");
        request.setValidTo(java.time.LocalDate.of(2099,12,31));
        request.setUserNm("홍길동");
        request.setUseYn("Y");
        request.setAuthorGrpIds(roleIds);
        return request;
    }

    private static UserUpdateRequest updateRequest(List<Long> roleIds) {
        UserUpdateRequest request = new UserUpdateRequest();
        request.setExternalNo("TEST-EXT");
        request.setValidTo(java.time.LocalDate.of(2099,12,31));
        request.setUserNm("홍길동");
        request.setUseYn("Y");
        request.setAuthorGrpIds(roleIds);
        request.setVersion(VERSION);
        return request;
    }

    private static UserUnlockRequest unlockRequest(Long... ids) {
        UserUnlockRequest request = new UserUnlockRequest();
        request.setUserIds(List.of(ids));
        request.setReason("본인 확인 완료");
        return request;
    }

    private static UserExportRequest exportRequest() {
        UserExportRequest request = new UserExportRequest();
        request.setDownloadReason("감사 자료 제출");
        return request;
    }

    private static CamelHashMap user(Long userId, String loginId) {
        CamelHashMap row = new CamelHashMap();
        row.put("user_id", userId);
        row.put("login_id", loginId);
        row.put("user_nm", "홍길동");
        row.put("lock_yn", "N");
        row.put("use_yn", "Y");
        return row;
    }

    private static CamelHashMap lockRow(Long userId, String lockYn) {
        CamelHashMap row = new CamelHashMap();
        row.put("user_id", userId);
        row.put("lock_yn", lockYn);
        return row;
    }
}
