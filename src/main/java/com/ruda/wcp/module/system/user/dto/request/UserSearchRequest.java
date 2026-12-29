package com.ruda.wcp.module.system.user.dto.request;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.user.dto.request.UserSearchRequest
 * 프로그램 목적: 사용자 목록 검색 조건을 받는다. 페이징(page, size)은 공통 PageCondition 을 상속한다.
 *  - 업무 설명: 예) /api/system/users?keyword=kim&amp;deptId=100&amp;lockYn=Y&amp;sort=USER_NM&amp;page=1&amp;size=20
 *               엑셀 다운로드(UserExportRequest)도 같은 조건을 상속해 목록과 결과가 일치하게 한다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 키워드·부서·권한그룹·상태·잠금·사용 필터  2) 정렬(enum 화이트리스트)  3) 페이징(상속)
 * 코딩 순서 : ① PageCondition 상속 → ② 필터 필드·검증 → ③ 정렬 기본값
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * ============================================================================
 */
@Getter // MyBatis XML 이 #{keyword} 등으로 읽음
@Setter // 쿼리 파라미터·JSON → DTO 바인딩
public class UserSearchRequest extends PageCondition {
    @jakarta.validation.constraints.Pattern(regexp = "ALL|STAFF|EXTERNAL") private String accountType = "ALL";
    @jakarta.validation.constraints.Pattern(regexp = "ALL|NORMAL|LOCKED|INACTIVE") private String accountState = "ALL";

    /** 로그인 ID 또는 사용자명 (부분 일치) */
    @Size(max = 50) // login_id·user_nm 컬럼 길이
    private String keyword;

    @Positive
    private Long deptId;

    /** 발령·관리자 화면에서 사용하는 쿼리 파라미터 별칭. */
    public void setDept_id(Long value) {
        this.deptId = value;
    }

    @Positive
    private Long authorGrpId;

    /** 계정 상태 코드 (공통코드 USER_STATUS: ACTIVE, LOCKED, DORMANT) */
    @Size(max = 20)
    @UpperSnakeCode
    private String statusCode;

    @YesNo
    private String lockYn;

    @YesNo
    private String useYn;

    /** 정렬 기준. 정의되지 않은 값은 바인딩 단계에서 400 */
    private UserSortType sort = UserSortType.LOGIN_ID;
}
