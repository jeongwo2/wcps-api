package com.ruda.wcp.module.system.user.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/** 사용자에게 부여된 권한그룹 1건 (사용자 상세). */
public record UserRoleResponse(Long authorGrpId, String authorGrpCode, String authorGrpNm, String useYn) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(UserRoleResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static UserRoleResponse from(CamelHashMap row) {
        return new UserRoleResponse(
                row.getLong("authorGrpId"),
                row.getString("authorGrpCode"),
                row.getString("authorGrpNm"),
                row.getString("useYn"));
    }
}
