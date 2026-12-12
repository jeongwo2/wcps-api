package com.ruda.wcp.module.system.organization.dto.request;
import java.time.LocalDateTime;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

/** 순서만 변경하며 부모 관계·원천 정보는 입력받지 않는다. */
public record DepartmentOrderRequest(@NotEmpty @Size(max = 200) List<@NotNull @Valid Item> items) {
    public record Item(@NotNull @Positive Long deptId, @Min(0) @Max(99999) int sortOrdr, @NotNull LocalDateTime version) {}
}
