package com.ruda.wcp.module.content.library.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.library.dto.request.LibraryFileSearchRequest
 * 프로그램 목적: 자료실 파일 검색 조건. 정렬은 등록 일시 최신순 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class LibraryFileSearchRequest extends PageCondition {

    @Size(max = 100)
    private String name; // 파일명 부분 일치

    @Size(max = 50)
    private String category;
}
