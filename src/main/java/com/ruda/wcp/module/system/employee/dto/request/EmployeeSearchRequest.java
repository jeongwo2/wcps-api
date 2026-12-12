package com.ruda.wcp.module.system.employee.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/** 사원 목록의 키워드·부서·재직·사용 상태와 페이징 조건. */
@Getter
@Setter
public class EmployeeSearchRequest extends PageCondition {

    @Size(max = 50)
    private String keyword;

    @Positive
    private Long deptId;

    @Pattern(regexp = "ACTIVE|ON_LEAVE|RETIRED")
    private String statusCode;

    @YesNo
    private String useYn = YesNo.Y;

    private EmployeeSortType sort = EmployeeSortType.EMPLOYEE_NO;
}
