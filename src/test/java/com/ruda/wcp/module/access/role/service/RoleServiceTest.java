package com.ruda.wcp.module.access.role.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.module.access.role.RoleErrorCode;
import com.ruda.wcp.module.access.role.dto.request.MenuPermissionSaveRequest;
import com.ruda.wcp.module.access.role.dto.request.MenuPermissionSaveRequest.MenuPermissionItem;
import com.ruda.wcp.module.access.role.dto.request.RoleSaveRequest;
import com.ruda.wcp.module.access.role.mapper.RoleMapper;
import com.ruda.wcp.module.access.role.model.AuthorGroup;
import com.ruda.wcp.shared.auth.AdministratorChecker;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private AdministratorChecker administratorChecker;

    @InjectMocks
    private RoleService roleService;

    @Test
    @DisplayName("메뉴 권한 저장은 SYS_ADMIN 사용자만 가능")
    void savePermissionsRejectsNonAdmin() {
        given(administratorChecker.requireAdministrator())
                .willThrow(new BusinessException(CommonErrorCode.FORBIDDEN));

        assertThatThrownBy(() -> roleService.saveMenuPermissions(1L, menuRequest(10L, 10L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(CommonErrorCode.FORBIDDEN);
        verify(roleMapper, never()).updateDataScope(any(), any(), any());
    }

    @Test
    @DisplayName("중복 메뉴 ID 는 저장하지 않는다")
    void savePermissionsRejectsDuplicateMenuIds() {
        allowAdministrator();
        given(roleMapper.selectRole(1L)).willReturn(Optional.of(role(1L, "SYS_ADMIN")));

        assertThatThrownBy(() -> roleService.saveMenuPermissions(1L, menuRequest(10L, 10L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(CommonErrorCode.INVALID_INPUT);
        verify(roleMapper, never()).updateDataScope(any(), any(), any());
    }

    @Test
    @DisplayName("최고관리자 그룹은 코드 변경 또는 미사용 처리할 수 없다")
    void updateProtectsAdministratorRole() {
        allowAdministrator();
        given(roleMapper.selectRole(1L)).willReturn(Optional.of(role(1L, "SYS_ADMIN")));
        RoleSaveRequest request = new RoleSaveRequest();
        request.setAuthorGrpCode("ROLE_RENAMED");
        request.setAuthorGrpNm("최고관리자");
        request.setUseYn("Y");

        assertThatThrownBy(() -> roleService.updateRole(1L, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(RoleErrorCode.ROLE_PROTECTED);
        verify(roleMapper, never()).updateRole(any(AuthorGroup.class));
    }

    @Test
    @DisplayName("SYS_ADMIN 그룹은 삭제하지 못한다")
    void deleteProtectsAdministratorRole() {
        allowAdministrator();
        given(roleMapper.selectRole(1L)).willReturn(Optional.of(role(1L, "SYS_ADMIN")));

        assertThatThrownBy(() -> roleService.deleteRoles(List.of(1L)))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(RoleErrorCode.ROLE_PROTECTED);
        verify(roleMapper, never()).deleteRole(1L);
    }

    @Test
    @DisplayName("메뉴 권한과 데이터 범위를 한 트랜잭션 요청으로 저장한다")
    void savePermissionsUpsertsRequestedRows() {
        allowAdministrator();
        given(roleMapper.selectRole(1L)).willReturn(Optional.of(role(1L, "SYS_ADMIN")));
        given(roleMapper.countActiveMenus(java.util.List.of(10L))).willReturn(1);
        given(roleMapper.updateDataScope(1L, "DEPT", "admin")).willReturn(1);
        MenuPermissionSaveRequest request = menuRequest(10L);

        roleService.saveMenuPermissions(1L, request);

        verify(roleMapper).deleteMenuPermissionsNotIn(1L, java.util.List.of(10L));
        verify(roleMapper).upsertMenuPermissions(1L, request.getMenuPermissions(), "admin");
    }

    @Test
    @DisplayName("권한그룹 선택 목록은 관리자만 조회하고 ID·코드·명을 반환한다")
    void roleOptions() {
        allowAdministrator();
        given(roleMapper.selectActiveRoleOptions()).willReturn(List.of(new com.ruda.wcp.global.util.CamelHashMap()
                .set("authorGrpId", 1L).set("authorGrpCode", "SYS_ADMIN").set("authorGrpNm", "시스템 운영자")));

        assertThat(roleService.getRoleOptions())
                .singleElement()
                .satisfies(option -> {
                    assertThat(option.authorGrpId()).isEqualTo(1L);
                    assertThat(option.authorGrpCode()).isEqualTo("SYS_ADMIN");
                });
    }

    private void allowAdministrator() {
        given(administratorChecker.requireAdministrator()).willReturn("admin");
    }

    private static AuthorGroup role(Long id, String code) {
        AuthorGroup role = new AuthorGroup();
        role.setAuthorGrpId(id);
        role.setAuthorGrpCode(code);
        return role;
    }

    private static MenuPermissionSaveRequest menuRequest(Long... ids) {
        MenuPermissionSaveRequest request = new MenuPermissionSaveRequest();
        request.setDataScopeCode("DEPT");
        request.setMenuPermissions(java.util.Arrays.stream(ids).map(id -> {
            MenuPermissionItem item = new MenuPermissionItem();
            item.setMenuId(id);
            item.setInquireYn("Y");
            item.setCreateYn("N");
            item.setUpdateYn("N");
            item.setDeleteYn("N");
            item.setExportYn("Y");
            return item;
        }).toList());
        return request;
    }
}
