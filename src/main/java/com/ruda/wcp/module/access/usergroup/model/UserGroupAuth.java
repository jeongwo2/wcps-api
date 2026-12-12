package com.ruda.wcp.module.access.usergroup.model;

import java.time.LocalDate;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.model.UserGroupAuth
 * 프로그램 목적: 사용자그룹-권한그룹 연계 테이블(tb_user_group_auth) 한 행을 담는 DB 매핑 객체(INSERT 파라미터용).
 *  - 업무 설명: 연계 종료는 삭제가 아니라 valid_to 설정(소프트 종료)으로 처리한다. author_grp_id 는 tb_author_grp 참조.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (사용자그룹 관리)
 * ============================================================================
 */
@Getter
@Setter
public class UserGroupAuth extends BaseAuditModel {

    /** PK (AUTO_INCREMENT) */
    private Long userGroupAuthId;
    /** 사용자그룹 ID (FK) */
    private Long userGroupId;
    /** 권한그룹 ID (FK → tb_author_grp) */
    private Long authorGrpId;
    /** 데이터 범위 코드 (ALL/DEPT/SELF 등) */
    private String dataScopeCode;
    /** 연계 적용 시작일 */
    private LocalDate validFrom;
    /** 연계 적용 종료일 (종료 시 설정) */
    private LocalDate validTo;
}
