package com.ruda.wcp.shared.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;

@ExtendWith(MockitoExtension.class)
class AdministratorCheckerTest {

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private AdminAccessMapper adminAccessMapper;

    @InjectMocks
    private AdministratorChecker administratorChecker;

    @Test
    @DisplayName("최고관리자면 로그인 ID 를 반환한다")
    void administrator() {
        given(currentUserProvider.getLoginId()).willReturn("admin");
        given(adminAccessMapper.countAdminAssignments("admin")).willReturn(1);

        assertThat(administratorChecker.requireAdministrator()).isEqualTo("admin");
    }

    @Test
    @DisplayName("최고관리자가 아니면 403")
    void notAdministrator() {
        given(currentUserProvider.getLoginId()).willReturn("user");
        given(adminAccessMapper.countAdminAssignments("user")).willReturn(0);

        assertThatThrownBy(() -> administratorChecker.requireAdministrator())
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(CommonErrorCode.FORBIDDEN);
    }
}
