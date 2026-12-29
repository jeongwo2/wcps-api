/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.request.PortalBoardSearchRequest
 * 프로그램 목적: 게시글 목록 검색 조건.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 게시판·검색어 2) 필터 3) 정렬(허용 값만)
 * 코딩 순서 : PageCondition 상속
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.board.dto.request;

import com.ruda.wcp.global.api.PageCondition;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PortalBoardSearchRequest extends PageCondition {
    @Positive
    private Long boardId;
    @Size(max = 100)
    private String keyword;
    @Pattern(regexp = "TITLE_BODY|TITLE|AUTHOR|COMMENT")
    private String searchType;        // 없으면 제목+내용
    @Size(max = 50)
    private String categoryName;
    @Positive
    private Long deptId;              // 부서 게시판에서 내 소속 중 하나
    private boolean mine;             // 내 글만
    private boolean hasFile;          // 첨부 있는 글만
    @Pattern(regexp = "LATEST|VIEWS|LIKES")
    private String sort;              // [주의] SQL 정렬은 <choose> 고정 문장만 사용
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 검색 조건 바인딩. 데이터 흐름: 쿼리 파라미터 → Mapper.
 *
 * [초보자 핵심 개념]
 * 1) 상속 : page·size 를 PageCondition 에서 물려받는다.
 * 2) 화이트리스트 : 정해 둔 값만 허용해 SQL 삽입을 막는다.
 * ============================================================================
 */
