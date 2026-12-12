package com.ruda.wcp.module.access.role.model;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AuthorGroup extends BaseAuditModel {

    private Long authorGrpId;
    private String authorGrpCode;
    private String authorGrpNm;
    private String authorDesc;
    private String dataScopeCode;
    /** 역할 구분 (SYS: 시스템관리자, BIZ: 업무·직책) */
    private String roleTypeCode;
    /** 권한 우선순위 (숫자가 낮을수록 우선 적용) */
    private Integer prioOrd;
    /** 기본 권한 7종: 조회·등록·수정·삭제·결재·엑셀·마스킹 해제 (Y/N) */
    private String actReadYn;
    private String actCreateYn;
    private String actUpdateYn;
    private String actDeleteYn;
    private String actApprYn;
    private String actExcelYn;
    private String actUnmaskYn;
    /** 시스템 기본 역할 여부 (Y 면 삭제·중지 차단). 서버만 설정하며 요청으로 받지 않는다 */
    private String sysDfltYn;
    private String useYn;
}
