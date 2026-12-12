package com.ruda.wcp.module.system.organization.dto.request;
import com.ruda.wcp.global.request.PageCondition;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class DepartmentMemberSearch extends PageCondition {
    @Pattern(regexp = "ALL|PRIMARY|CONCURRENT") private String affiliation = "ALL";
    @Size(max = 100) private String keyword = "";
}
