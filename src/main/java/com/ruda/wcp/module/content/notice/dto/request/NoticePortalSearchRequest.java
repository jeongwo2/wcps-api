/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.dto.request.NoticePortalSearchRequest
 * 프로그램 목적: 사용자 공지 목록·요약·이웃글 조건.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 범위·분류 2) 기간 3) 검색·정렬
 * 코딩 순서 : PageCondition 상속
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.12.29  WCPS    게시판·공지 포털 설계 구현
 * ============================================================================
 */
package com.ruda.wcp.module.content.notice.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.api.PageCondition;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class NoticePortalSearchRequest extends PageCondition {
    @Size(max = 100)
    private String title;          // 기존 화면의 제목 검색
    @Size(max = 30)
    private String category;
    @Pattern(regexp = "ALL|COMPANY|MY_DEPT|UNREAD")
    private String scope;
    @Positive
    private Long deptId;           // 내 소속 부서 중 하나
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;        // 게시일 시작
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;          // 게시일 끝(포함)
    @Size(min = 2, max = 100)
    private String keyword;
    @Pattern(regexp = "TITLE_BODY|TITLE|DEPT")
    private String searchType;
    @Pattern(regexp = "LATEST|VIEWS")
    private String sort;
    private boolean separatePinned; // true 면 필독을 pinned 배열로 분리(기본은 한 목록)
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 검색 조건. 데이터 흐름: 쿼리 → Mapper.
 *
 * [초보자 핵심 개념]
 * 1) @DateTimeFormat : 2026-12-29 형식 문자열을 날짜로 바꾼다.
 * 2) 기본값 false : 기존 화면 동작을 바꾸지 않는 선택 옵션.
 * ============================================================================
 */
