package com.ruda.wcp.module.content.library.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.model.LibraryGroup
 * 프로그램 목적: 자료실 분류 그룹(tb_file_grp) 1행. 분류(서식·매뉴얼 등)마다 그룹 1개
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class LibraryGroup extends BaseAuditModel {

    private Long fileGrpId;
    private String refType;
    private String refId;
}
