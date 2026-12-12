package com.ruda.wcp.module.access.role.dto.request;

import java.util.List;

import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class MenuPermissionSaveRequest {

    @NotBlank
    @Pattern(regexp = "^(ALL|DEPT|SELF)$")
    private String dataScopeCode;

    @NotNull
    @Size(max = 1000)
    @Valid
    private List<MenuPermissionItem> menuPermissions;

    @Getter
    @Setter
    public static class MenuPermissionItem {

        @NotNull
        @Positive
        private Long menuId;

        @NotBlank
        @YesNo
        private String inquireYn;

        // [변경 2026.11.12] registerYn → createYn·updateYn, excelYn → exportYn (tb_author_menu 컬럼 변경)
        @NotBlank
        @YesNo
        private String createYn;

        @NotBlank
        @YesNo
        private String updateYn;

        @NotBlank
        @YesNo
        private String deleteYn;

        @NotBlank
        @YesNo
        private String exportYn;
    }
}
