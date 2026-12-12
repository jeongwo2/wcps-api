package com.ruda.wcp.module.access.usergroup.dto.response;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.response.MemberAddResultResponse
 * 프로그램 목적: 구성원 일괄 추가 결과(성공·중복 건너뜀·실패 건수).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
public record MemberAddResultResponse(int success, int duplicate, int failed) {
}
