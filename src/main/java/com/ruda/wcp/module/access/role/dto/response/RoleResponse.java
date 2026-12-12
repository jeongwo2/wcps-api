package com.ruda.wcp.module.access.role.dto.response;

import com.ruda.wcp.module.access.role.model.AuthorGroup;

public record RoleResponse(
        Long authorGrpId,
        String authorGrpCode,
        String authorGrpNm,
        String authorDesc,
        String dataScopeCode,
        String useYn,
        String roleTypeCode,
        Integer prioOrd,
        String actReadYn,
        String actCreateYn,
        String actUpdateYn,
        String actDeleteYn,
        String actApprYn,
        String actExcelYn,
        String actUnmaskYn,
        String sysDfltYn) {

    /** 기본 속성만으로 만드는 생성자(역할 속성은 기본값). 기존 호출부·테스트 호환용. */
    public RoleResponse(Long authorGrpId, String authorGrpCode, String authorGrpNm, String authorDesc,
            String dataScopeCode, String useYn) {
        this(authorGrpId, authorGrpCode, authorGrpNm, authorDesc, dataScopeCode, useYn,
                "BIZ", 100, "Y", "N", "N", "N", "N", "N", "N", "N");
    }

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(RoleResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param role 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static RoleResponse from(AuthorGroup role) {
        return new RoleResponse(
                role.getAuthorGrpId(),
                role.getAuthorGrpCode(),
                role.getAuthorGrpNm(),
                role.getAuthorDesc(),
                role.getDataScopeCode(),
                role.getUseYn(),
                role.getRoleTypeCode(),
                role.getPrioOrd(),
                role.getActReadYn(),
                role.getActCreateYn(),
                role.getActUpdateYn(),
                role.getActDeleteYn(),
                role.getActApprYn(),
                role.getActExcelYn(),
                role.getActUnmaskYn(),
                role.getSysDfltYn());
    }
}
