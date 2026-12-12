package com.ruda.wcp.module.master.sysconfig.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSearchRequest
 * 프로그램 목적: 환경설정 목록 검색 조건 (설정 키 부분 일치, 사용여부). 정렬은 설정 키 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class SysConfigSearchRequest extends PageCondition {

    @Size(max = 50)
    private String keyword;

    @YesNo
    private String useYn;
}
