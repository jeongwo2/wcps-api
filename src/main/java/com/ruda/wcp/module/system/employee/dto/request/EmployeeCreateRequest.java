package com.ruda.wcp.module.system.employee.dto.request;

import com.ruda.wcp.module.system.employee.model.Employee;

/** 사원 등록 요청. */
public class EmployeeCreateRequest extends EmployeeBaseRequest {

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public Employee toModel() {
        return toModel(null);
    }
}
