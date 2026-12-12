package com.ruda.wcp.module.access.role.dto.request;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoleSearchRequest {

    @Size(max = 100)
    private String keyword;
}
