package com.ruda.wcp.module.access.usergroup.model;

import java.time.LocalDate;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.model.UserGroupMember
 * 프로그램 목적: 사용자그룹 구성원 테이블(tb_user_group_member) 한 행을 담는 DB 매핑 객체(INSERT 파라미터용).
 *  - 업무 설명: 구성원 제외는 삭제가 아니라 valid_to 설정(소프트 종료)으로 처리한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (사용자그룹 관리)
 * ============================================================================
 */
@Getter
@Setter
public class UserGroupMember extends BaseAuditModel {

    /** PK (AUTO_INCREMENT) */
    private Long userGroupMemberId;
    /** 사용자그룹 ID (FK) */
    private Long userGroupId;
    /** 사용자 ID (FK) */
    private Long userId;
    /** 그룹 내 역할 코드 (OWNER/MANAGER/MEMBER) */
    private String groupRoleCode;
    /** 구성원 적용 시작일 */
    private LocalDate validFrom;
    /** 구성원 적용 종료일 (종료 시 설정) */
    private LocalDate validTo;
    /** 최근 변경 사유 */
    private String changeReason;
}
