package com.ruda.wcp.module.access.userrole.model;

import java.time.LocalDate;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/** 사용자별 권한 매핑(tb_user_author) 등록·수정 파라미터 모델 (조회 결과는 CamelHashMap). 감사 컬럼은 BaseAuditModel 이 제공한다. */
@Getter
@Setter
public class UserAuthority extends BaseAuditModel {

    private Long userAuthorId;
    private Long userId;
    private Long sysId;
    private Long authorGrpId;
    private LocalDate validFrom;
    private LocalDate validTo;
}
