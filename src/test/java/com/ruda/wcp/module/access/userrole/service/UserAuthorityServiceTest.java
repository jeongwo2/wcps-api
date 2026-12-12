package com.ruda.wcp.module.access.userrole.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.access.userrole.dto.request.RoleUserAssignmentRequest;
import com.ruda.wcp.module.access.userrole.dto.request.UserAuthorityCopyRequest;
import com.ruda.wcp.module.access.userrole.dto.response.RoleUserAssignmentResultResponse;
import com.ruda.wcp.module.access.userrole.mapper.UserAuthorityMapper;
import com.ruda.wcp.module.access.userrole.model.UserAuthority;
import com.ruda.wcp.module.access.userrole.model.UserAuthorityHistory;
import com.ruda.wcp.shared.auth.AdministratorChecker;

@ExtendWith(MockitoExtension.class)
class UserAuthorityServiceTest {

    @Mock
    private UserAuthorityMapper userAuthorityMapper;

    @Mock
    private AdministratorChecker administratorChecker;

    @InjectMocks
    private UserAuthorityService userAuthorityService;

    @Test
    @DisplayName("권한 사원 일괄 추가는 매핑과 사유가 있는 이력을 함께 저장한다")
    void addsRoleUsersAndHistory() {
        Long roleId = 20L;
        Long userId = 30L;
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        given(userAuthorityMapper.selectRoleGroup(roleId)).willReturn(Optional.of(role("Y")));
        given(userAuthorityMapper.selectUserHeader(userId)).willReturn(Optional.of(new CamelHashMap()));
        given(userAuthorityMapper.countActiveSystem(10L)).willReturn(1);
        given(userAuthorityMapper.countActiveUser(userId)).willReturn(1);
        given(userAuthorityMapper.countActiveRoleGroupInSystem(10L, roleId)).willReturn(1);
        given(userAuthorityMapper.countDuplicateAuthority(userId, 10L, roleId)).willReturn(0);
        willAnswer(invocation -> {
            invocation.<UserAuthority>getArgument(0).setUserAuthorId(40L);
            return 1;
        }).given(userAuthorityMapper).insertUserAuthority(any());

        RoleUserAssignmentResultResponse result = userAuthorityService.updateRoleUsers(roleId,
                request(userId, null, "업무 담당 변경"));

        assertThat(result).isEqualTo(new RoleUserAssignmentResultResponse(roleId, 1, 0));
        verify(userAuthorityMapper).insertHistories(argThat(histories -> histories.size() == 1
                && histories.get(0).getUserId().equals(userId)
                && histories.get(0).getUserAuthorId().equals(40L)
                && histories.get(0).getActionCode().equals("GRANT")
                && histories.get(0).getChangeReason().equals("업무 담당 변경")));
    }

    @Test
    @DisplayName("권한 사원 회수는 현재 매핑 버전과 이전 유효기간을 이력에 남긴다")
    void removesRoleUsersAndHistory() {
        Long roleId = 20L;
        Long userId = 30L;
        LocalDate validFrom = LocalDate.of(2026, 1, 1);
        LocalDateTime version = LocalDateTime.of(2026, 11, 17, 12, 0);
        CamelHashMap mapping = new CamelHashMap()
                .set("authorGrpId", roleId)
                .set("userAuthorId", 40L)
                .set("updatedAt", version)
                .set("validFrom", validFrom)
                .set("validTo", null);
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        given(userAuthorityMapper.selectRoleGroup(roleId)).willReturn(Optional.of(role("Y")));
        given(userAuthorityMapper.selectUserHeader(userId)).willReturn(Optional.of(new CamelHashMap()));
        given(userAuthorityMapper.selectUserAuthorities(userId, 10L)).willReturn(java.util.List.of(mapping));
        given(userAuthorityMapper.deleteUserAuthority(40L, version)).willReturn(1);

        RoleUserAssignmentResultResponse result = userAuthorityService.updateRoleUsers(roleId,
                request(null, userId, "권한 회수"));

        assertThat(result).isEqualTo(new RoleUserAssignmentResultResponse(roleId, 0, 1));
        verify(userAuthorityMapper).insertHistories(argThat(histories -> histories.size() == 1
                && histories.get(0).getActionCode().equals("REVOKE")
                && histories.get(0).getPrevValidFrom().equals(validFrom)
                && histories.get(0).getChangeReason().equals("권한 회수")));
    }

    @Test
    @DisplayName("이미 부여된 권한은 일괄 요청을 거부한다")
    void rejectsDuplicateRoleUsers() {
        Long roleId = 20L;
        Long userId = 30L;
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        given(userAuthorityMapper.selectRoleGroup(roleId)).willReturn(Optional.of(role("Y")));
        given(userAuthorityMapper.countActiveSystem(10L)).willReturn(1);
        given(userAuthorityMapper.selectUserHeader(userId)).willReturn(Optional.of(new CamelHashMap()));
        given(userAuthorityMapper.countActiveUser(userId)).willReturn(1);
        given(userAuthorityMapper.countActiveRoleGroupInSystem(10L, roleId)).willReturn(1);
        given(userAuthorityMapper.countDuplicateAuthority(userId, 10L, roleId)).willReturn(1);

        assertThatThrownBy(() -> userAuthorityService.updateRoleUsers(roleId, request(userId, null, "권한 추가")))
                .isInstanceOf(BusinessException.class);
        verify(userAuthorityMapper, never()).insertUserAuthority(any());
        verify(userAuthorityMapper, never()).insertHistories(any());
    }

    @Test
    @DisplayName("다른 부서 사용자에게 권한 복사를 요청하면 변경 전에 거부한다")
    void rejectsCrossDepartmentAuthorityCopy() {
        Long sourceUserId = 30L;
        Long targetUserId = 31L;
        given(administratorChecker.requireAdministrator()).willReturn("admin");
        given(userAuthorityMapper.selectUserHeader(sourceUserId))
                .willReturn(Optional.of(new CamelHashMap().set("deptId", 10L)));
        given(userAuthorityMapper.selectUserHeader(targetUserId))
                .willReturn(Optional.of(new CamelHashMap().set("deptId", 20L)));

        UserAuthorityCopyRequest request = new UserAuthorityCopyRequest();
        request.setSourceUserId(sourceUserId);
        request.setTargetUserIds(java.util.List.of(targetUserId));
        request.setAuthorityIds(java.util.List.of(40L));

        assertThatThrownBy(() -> userAuthorityService.copyAuthorities(request))
                .isInstanceOf(BusinessException.class);
        verify(userAuthorityMapper, never()).selectAuthoritiesByIds(any(), any());
        verify(userAuthorityMapper, never()).insertUserAuthority(any());
        verify(userAuthorityMapper, never()).insertHistories(any());
    }

    private static CamelHashMap role(String useYn) {
        return new CamelHashMap().set("sysId", 10L).set("useYn", useYn);
    }

    private static RoleUserAssignmentRequest request(Long addUserId, Long removeUserId, String reason) {
        RoleUserAssignmentRequest request = new RoleUserAssignmentRequest();
        request.setAddUserIds(addUserId == null ? java.util.List.of() : java.util.List.of(addUserId));
        request.setRemoveUserIds(removeUserId == null ? java.util.List.of() : java.util.List.of(removeUserId));
        request.setRequestReason(reason);
        return request;
    }
}
