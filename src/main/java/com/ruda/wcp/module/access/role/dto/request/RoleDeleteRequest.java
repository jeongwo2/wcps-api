package com.ruda.wcp.module.access.role.dto.request;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RoleDeleteRequest {

    @NotEmpty
    @Size(max = 500)
    private List<@Positive Long> authorGrpIds;
}
