package com.ruda.wcp.module.devportal.standard.dto.request;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.util.StringUtils;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: StandardReviewQuery.java
 * 프로그램 목적: 데이터 사전 검토 탭의 상태·담당·유형·검색·정렬 조건을 전달한다.
 * 코딩 순서: 화면 검색값 바인딩 → 허용값 검증 → SQL 검색 패턴 변환
 * 변경이력: 2026.12.28 검토 탭 서버 페이징 조건 추가
 * ============================================================================
 */
@Getter
@Setter
public class StandardReviewQuery extends PageCondition {
    public enum State { WAIT, MINE, SUPP, TODAY_DONE, ALL }
    public enum Assignment { UNASSIGNED_MINE, MINE, ALL }
    public enum Type { TERM, WORD, DOMAIN }
    public enum Sort { submitted_asc, submitted_desc, type }

    private State st = State.WAIT;
    private Assignment assignee = Assignment.UNASSIGNED_MINE;
    private Type type;
    private Sort sort = Sort.submitted_asc;
    @Size(max = 100)
    private String q;

    public String getKeywordPattern() {
        return StringUtils.toLikePattern(q);
    }
}

/*
 * [코드 리뷰] 검토 검색에는 담당 사용자 ID를 받는 필드가 없다. 실제 사용자 범위는 서비스가 결정한다.
 * [핵심 개념] 1) Enum으로 상태·정렬 선택값을 제한한다. 2) PageCondition은 페이지 크기와 SQL 오프셋을 계산한다.
 */
