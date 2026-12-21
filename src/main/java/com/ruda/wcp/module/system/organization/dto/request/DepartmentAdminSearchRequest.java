package com.ruda.wcp.module.system.organization.dto.request;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 부서 트리와 엑셀에 공통으로 쓰는 관리자 조회 조건. */
@Getter
@Setter
public class DepartmentAdminSearchRequest {
    @Size(max = 50)
    private String keyword = "";

    @Size(max = 30)
    private String mgrKeyword = "";

    @NotNull
    @Pattern(regexp = "ALL|HR|LOCAL")
    private String srcTypeCode = "ALL";

    @NotNull
    @Pattern(regexp = "ALL|Y|N")
    private String useYn = "Y";

    private boolean includeInactive;

    public void setMgr_keyword(String value) { this.mgrKeyword = value; }
    public void setSrc_type_code(String value) { this.srcTypeCode = value; }
    public void setUse_yn(String value) { this.useYn = value; }
    public void setInclude_inactive(boolean value) { this.includeInactive = value; }
}
