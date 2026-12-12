package com.ruda.wcp.module.system.employee.dto.request;

import java.time.LocalDateTime;

import com.ruda.wcp.module.system.employee.model.Employee;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

/** 사원 수정 요청. version은 상세 조회 시 받은 updated_at 값이다. */
@Getter
@Setter
public class EmployeeUpdateRequest extends EmployeeBaseRequest {

    @NotNull
    private LocalDateTime version;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param employeeId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public Employee toModel(Long employeeId) {
        return super.toModel(employeeId);
    }
}
