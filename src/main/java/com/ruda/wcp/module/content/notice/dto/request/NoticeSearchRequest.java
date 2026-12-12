package com.ruda.wcp.module.content.notice.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import com.ruda.wcp.module.content.notice.NoticePatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.dto.request.NoticeSearchRequest
 * 프로그램 목적: 공지 검색 조건. 정렬은 상단 고정 우선, 같으면 최신순 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class NoticeSearchRequest extends PageCondition {

    @Size(max = 100)
    private String title; // 제목 부분 일치

    @Size(max = 30)
    private String category;

    @Pattern(regexp = NoticePatterns.STATUS)
    private String statusCode;
}
