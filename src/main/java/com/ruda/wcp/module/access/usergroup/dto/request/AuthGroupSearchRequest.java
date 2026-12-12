package com.ruda.wcp.module.access.usergroup.dto.request;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.AuthGroupSearchRequest
 * 프로그램 목적: 권한그룹 후보·연계 목록 공통 검색 조건(키워드 + 페이징). groupId 는 경로값(Service 설정).
 *  - 업무 설명: 후보 조회는 연계 여부 플래그 포함, 연계 조회는 활성 연계만 반환(Service 분기).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class AuthGroupSearchRequest extends PageCondition {

    /** 대상 그룹 ID (경로값, Service 설정) */
    private Long groupId;

    /** 권한그룹 코드·명 부분 일치 */
    @Size(max = 100)
    private String keyword;
}
