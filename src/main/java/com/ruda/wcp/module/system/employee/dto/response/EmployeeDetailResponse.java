package com.ruda.wcp.module.system.employee.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.employee.EmployeeStatus;

/** 사원 상세 응답. 개인정보 접근 이력 기록 후 상세 화면에 필요한 값만 반환한다. */
public record EmployeeDetailResponse(
        Long employeeId,
        String employeeNo,
        String employeeCardNo,
        String employeeNm,
        Long deptId,
        String deptNm,
        String positionCode,
        String dutyCode,
        String positionNm,
        String dutyNm,
        String statusCode,
        String statusNm,
        String email,
        String mobileNo,
        String extensionNo,
        String useYn,
        LocalDateTime createdAt,
        String createdBy,
        LocalDateTime updatedAt,
        String updatedBy,
        LocalDateTime version) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(EmployeeDetailResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static EmployeeDetailResponse from(CamelHashMap row) {
        LocalDateTime updatedAt = row.getLocalDateTime("updatedAt");
        String statusCode = row.getString("statusCode");
        return new EmployeeDetailResponse(
                row.getLong("employeeId"),
                row.getString("employeeNo"),
                row.getString("employeeCardNo"),
                row.getString("employeeNm"),
                row.getLong("deptId"),
                row.getString("deptNm"),
                row.getString("positionCode"),
                row.getString("dutyCode"),
                row.getString("positionNm"),
                row.getString("dutyNm"),
                statusCode,
                EmployeeStatus.labelOf(statusCode),
                row.getString("email"),
                row.getString("mobileNo"),
                row.getString("extensionNo"),
                row.getString("useYn"),
                row.getLocalDateTime("createdAt"),
                row.getString("createdBy"),
                updatedAt,
                row.getString("updatedBy"),
                updatedAt);
    }
}
