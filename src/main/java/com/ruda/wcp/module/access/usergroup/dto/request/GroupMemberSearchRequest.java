package com.ruda.wcp.module.access.usergroup.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.GroupMemberSearchRequest
 * 프로그램 목적: 그룹 구성원 목록 검색 조건(키워드 + 상태 + 페이징). groupId 는 경로값(Service 설정).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class GroupMemberSearchRequest extends PageCondition {

    /** 대상 그룹 ID (경로값, Service 설정) */
    private Long groupId;

    /** 성명·로그인 ID 부분 일치 */
    @Size(max = 100)
    private String keyword;

    /** 구성원 상태(활성/종료, null 이면 전체). 기준일은 오늘 */
    private MemberStatus memberStatus;
}
