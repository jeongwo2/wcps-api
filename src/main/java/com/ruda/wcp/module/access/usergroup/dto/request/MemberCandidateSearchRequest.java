package com.ruda.wcp.module.access.usergroup.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.UpperSnakeCode;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.MemberCandidateSearchRequest
 * 프로그램 목적: 구성원 후보(사용자) 검색 조건. 조직·직급·직책·키워드로 사용자를 찾고 그룹 포함 여부를 함께 조회한다.
 *  - 업무 설명: gradeCode→tb_user.position_code(직급), positionCode→tb_user.duty_code(직책). groupId 는 경로값(Service 설정).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class MemberCandidateSearchRequest extends PageCondition {

    /** 대상 그룹 ID (경로값, Service 에서 설정 - 클라이언트 입력 무시) */
    private Long groupId;

    /** 소속 부서 ID */
    @Positive
    private Long deptId;

    /** 직급 코드 (tb_user.position_code) */
    @UpperSnakeCode
    @Size(max = 20)
    private String gradeCode;

    /** 직책 코드 (tb_user.duty_code) */
    @UpperSnakeCode
    @Size(max = 20)
    private String positionCode;

    /** 성명·로그인 ID 부분 일치 */
    @Size(max = 100)
    private String keyword;
}
