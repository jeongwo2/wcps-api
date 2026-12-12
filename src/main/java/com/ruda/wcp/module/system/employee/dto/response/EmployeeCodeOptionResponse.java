package com.ruda.wcp.module.system.employee.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/** 사원 등록·수정 화면의 직급·직책 선택 항목. 사용자에게는 name(한글명)을 보여 주고 code 를 저장한다. */
public record EmployeeCodeOptionResponse(String groupCode, String code, String name) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(EmployeeCodeOptionResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static EmployeeCodeOptionResponse from(CamelHashMap row) {
        return new EmployeeCodeOptionResponse(
                row.getString("groupCode"), row.getString("code"), row.getString("name"));
    }
}
