package com.ruda.wcp.module.system.user.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * 사용자(tb_user) 등록·수정 파라미터 모델.
 * [보안] passwordHash 는 INSERT 전용이며 조회 SQL 에서 선택하지 않는다. toString 에서도 제외한다.
 */
@Getter
@Setter
@ToString(exclude = "passwordHash") // 로그 출력 시 비밀번호 해시 노출 방지
public class User extends BaseAuditModel {
    private String externalNo;
    private String userNmEn;
    private String extensionTel;
    private String adminMemo;
    private String authTypeCode = "LOCAL";
    private java.time.LocalDate validFrom = java.time.LocalDate.of(1900, 1, 1);
    private java.time.LocalDate validTo = java.time.LocalDate.of(9999, 12, 31);

    private Long userId;
    private String loginId;
    /** 연결된 직원 ID(tb_employee). 있으면 이름·부서·직급·직책·연락처는 직원 값을 쓰고 아래 프로필 필드는 null 로 저장한다. */
    private Long employeeId;
    private String userNm;
    private String passwordHash;
    private Long deptId;
    private String positionCode;
    private String dutyCode;
    private String email;
    private String mobileNo;
    private String useYn;
}
