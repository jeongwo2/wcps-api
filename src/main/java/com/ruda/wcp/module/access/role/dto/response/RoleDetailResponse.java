package com.ruda.wcp.module.access.role.dto.response;

import java.util.List;

public record RoleDetailResponse(RoleResponse role, List<MenuPermissionResponse> menus) {

    public RoleDetailResponse {
        menus = List.copyOf(menus);
    }
}
