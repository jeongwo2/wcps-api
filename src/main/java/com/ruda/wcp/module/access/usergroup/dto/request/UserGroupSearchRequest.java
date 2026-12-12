package com.ruda.wcp.module.access.usergroup.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.UserGroupSearchRequest
 * 프로그램 목적: 사용자그룹 목록 화면의 검색 조건을 받는다. 페이징은 공통 PageCondition 상속.
 *  - 업무 설명: GET /api/user-groups?groupTypeCode=&useYn=&groupName=&memberKeyword=&sort=&page=&size=
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class UserGroupSearchRequest extends PageCondition {

    /** 그룹 유형 코드 */
    @UpperSnakeCode
    @Size(max = 20)
    private String groupTypeCode;

    /** 사용 여부 (Y/N) */
    @YesNo
    private String useYn;

    /** 그룹명 (부분 일치) */
    @Size(max = 100)
    private String groupName;

    /** 구성원 키워드 (성명·로그인 ID 부분 일치하는 구성원이 있는 그룹) */
    @Size(max = 100)
    private String memberKeyword;

    /** 정렬 기준 */
    private UserGroupSortType sort = UserGroupSortType.GROUP_CODE;
}

/* ============================================================================
 * [코드 리뷰] 검색 조건 DTO. memberKeyword 는 EXISTS 서브쿼리로 활성 구성원 매칭.
 * ============================================================================
 */
