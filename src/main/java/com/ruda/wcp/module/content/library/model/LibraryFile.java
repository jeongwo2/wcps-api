package com.ruda.wcp.module.content.library.model;

import com.ruda.wcp.global.audit.BaseAuditModel;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.model.LibraryFile
 * 프로그램 목적: 자료실 파일(tb_file) 1행. 등록·수정 파라미터 모델
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter // MyBatis 결과 매핑용. 외부 입력은 Request DTO 의 toModel() 로만 채운다
public class LibraryFile extends BaseAuditModel {

    private Long fileId;
    private Long fileGrpId;
    private String orgnlFileNm;
    private String srvrFileNm;
    private String storageKey;
    private Long fileSzCnt;
    private String fileExtn;
}
