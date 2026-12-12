package com.ruda.wcp.module.content.notice.dto.request;

import jakarta.validation.constraints.NotBlank;
import com.ruda.wcp.module.content.notice.NoticePatterns;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.dto.request.NoticeStatusRequest
 * 프로그램 목적: 공지 게시 상태(게시·게시중지) 변경 요청. PK 는 URL 경로로 받는다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class NoticeStatusRequest {

    @NotBlank
    @Pattern(regexp = NoticePatterns.STATUS)
    private String statusCode;
}
