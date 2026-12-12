package com.ruda.wcp.module.system.employee.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;
import com.ruda.wcp.module.system.employee.EmployeeStatus;

/** 사원 목록 응답. 연락처는 목록에서 마스킹하고 인사카드번호는 반환하지 않는다. */
public record EmployeeResponse(
        Long employeeId,
        String employeeNo,
        String employeeNm,
        Long deptId,
        String deptNm,
        String positionCode,
        String dutyCode,
        String positionNm,
        String dutyNm,
        String statusCode,
        String statusNm,
        String emailMasked,
        String mobileNoMasked,
        String extensionNo,
        String useYn,
        LocalDateTime updatedAt) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(EmployeeResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static EmployeeResponse from(CamelHashMap row) {
        String email = row.getString("email");
        String mobileNo = row.getString("mobileNo");
        return new EmployeeResponse(
                row.getLong("employeeId"),
                row.getString("employeeNo"),
                row.getString("employeeNm"),
                row.getLong("deptId"),
                row.getString("deptNm"),
                row.getString("positionCode"),
                row.getString("dutyCode"),
                row.getString("positionNm"),
                row.getString("dutyNm"),
                row.getString("statusCode"),
                EmployeeStatus.labelOf(row.getString("statusCode")),
                email == null ? null : MaskingUtils.maskEmail(email),
                mobileNo == null ? null : MaskingUtils.maskPhone(mobileNo),
                row.getString("extensionNo"),
                row.getString("useYn"),
                row.getLocalDateTime("updatedAt"));
    }
}
