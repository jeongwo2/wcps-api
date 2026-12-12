package com.ruda.wcp.module.master.commoncode.dto.request;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.commoncode.dto.request.CodeGroupSearchRequest
 * 프로그램 목적: 코드그룹 목록 화면의 검색 조건을 받는다. 페이징(page, size)은 공통 PageCondition 을 상속한다.
 *  - 업무 설명: GET 쿼리 파라미터로 받는다. 예) /api/master/code-groups?keyword=YN&amp;useYn=Y&amp;sort=CODE_GRP_NM&amp;page=1&amp;size=20
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 키워드·사용여부 조건  2) 정렬 기준(화이트리스트 enum)  3) 페이징(상속)
 * 코딩 순서 : ① PageCondition 상속 → ② 검색 필드·검증 → ③ 정렬 enum 기본값
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성 (MyBatis XML 이 #{keyword} 등으로 값을 읽을 때 사용)
@Setter // setter 자동 생성 (쿼리 파라미터 → DTO 바인딩)
public class CodeGroupSearchRequest extends PageCondition {

    /** 코드그룹 코드 또는 명 (부분 일치) */
    @Size(max = 100) // 과도하게 긴 검색어 차단 (DB 부하 방지)
    private String keyword;

    @YesNo // Y/N 외 값은 400
    private String useYn;

    /** 정렬 기준. enum 이라 정의되지 않은 값(예: "code_grp_id;DROP")은 바인딩 단계에서 400 으로 거부된다 */
    private CodeGroupSortType sort = CodeGroupSortType.CODE_GRP_CODE;
}

/* ============================================================================
 * [코드 리뷰] 검색 조건 DTO. 데이터 흐름: 쿼리 파라미터 → DTO(@ModelAttribute) → @Valid → Mapper XML 의 where·order by·limit.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) enum 정렬 화이트리스트 : 화면이 보낸 문자열을 ORDER BY 에 그대로 넣으면 SQL Injection 이 된다. 허용 값만 enum 으로 받는다.
 * 2) 공통 부모(PageCondition) : 모든 목록 검색 DTO 가 상속하면 page·size 검증과 offset 계산을 한 번만 구현하면 된다.
 * ============================================================================
 */
