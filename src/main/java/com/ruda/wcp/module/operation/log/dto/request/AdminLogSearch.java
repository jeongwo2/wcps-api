package com.ruda.wcp.module.operation.log.dto.request;

import com.ruda.wcp.global.api.PageCondition;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminLogSearch extends PageCondition {
    @Size(max = 40)
    private String from;
    @Size(max = 40)
    private String to;
    @Size(max = 100)
    private String keyword;
    @Size(max = 20)
    private String result;
    @Size(max = 20)
    private String status;
    @Size(max = 20)
    private String accessType;
    @Size(max = 30)
    private String denyType;
    @Size(max = 50)
    private String resourceType;
    @Positive
    private Long sysId;

    public void setAccess_type(String value) { setAccessType(value); }
    public void setDeny_type(String value) { setDenyType(value); }
    public void setResource_type(String value) { setResourceType(value); }
    public void setSys_id(Long value) { setSysId(value); }
}
