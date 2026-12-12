package com.ruda.wcp.module.access.usergroup.model;

import java.time.LocalDate;

import com.ruda.wcp.global.model.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.model.UserGroup
 * 프로그램 목적: 사용자그룹 테이블(tb_user_group) 한 행을 담는 DB 매핑 객체.
 *  - 업무 설명: API 응답에 직접 노출하지 않는다 → 응답은 UserGroupResponse 로 변환. 동시성은 updated_at(version).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (사용자그룹 관리)
 * ============================================================================
 */
@Getter
@Setter
public class UserGroup extends BaseAuditModel {

    /** PK (AUTO_INCREMENT) */
    private Long userGroupId;
    /** 그룹 코드 (UNIQUE) */
    private String groupCode;
    /** 그룹명 */
    private String groupNm;
    /** 그룹 유형 코드 (PROJECT/TASK/DEPT 등) */
    private String groupTypeCode;
    /** 상위 그룹 ID (self, 최상위는 null) */
    private Long parentGroupId;
    /** 그룹 설명 */
    private String groupDesc;
    /** 적용 시작일 */
    private LocalDate validFrom;
    /** 적용 종료일 (무기한 null) */
    private LocalDate validTo;
    /** 사용 여부 (Y/N) */
    private String useYn;
}
