package com.ruda.wcp.module.system.userleave.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import com.ruda.wcp.module.system.userleave.LeavePatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.dto.request.LeaveSearchRequest
 * 프로그램 목적: 휴직·퇴사 신청 검색 조건. 정렬은 신청 최신순 고정
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class LeaveSearchRequest extends PageCondition {

    @Size(max = 50)
    private String keyword; // 사원명 또는 로그인 ID 부분 일치

    @Pattern(regexp = LeavePatterns.TYPE)
    private String leaveTypeCode;

    @Pattern(regexp = "^(REQUESTED|APPROVED|REJECTED|CANCELED)$")
    private String statusCode;
}
