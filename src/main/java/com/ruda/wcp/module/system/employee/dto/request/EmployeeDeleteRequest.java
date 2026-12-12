package com.ruda.wcp.module.system.employee.dto.request;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 사원 삭제 요청. 실제 데이터는 보존하고 사용 여부를 N으로 바꾸는 논리 삭제다. */
@Getter
@Setter
public class EmployeeDeleteRequest {

    @NotNull
    private LocalDateTime version;
}
