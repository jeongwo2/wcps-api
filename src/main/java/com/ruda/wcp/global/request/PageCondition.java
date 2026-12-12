package com.ruda.wcp.global.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.request.PageCondition
 * 프로그램 목적: 목록 조회의 페이지 번호·크기를 검증하고 SQL OFFSET 을 계산한다. 업무별 검색 DTO 가 상속한다.
 *  - 업무 설명: MyBatis 에서 LIMIT #{size} OFFSET #{offset} 으로 사용. page 는 1부터 시작.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) page·size 범위 검증  2) offset 계산
 * 코딩 순서 : ① 기본값·최대값 상수 → ② 검증 어노테이션 → ③ getOffset
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성 (MyBatis 가 #{size}, #{offset} 으로 읽음)
@Setter // setter 자동 생성 (쿼리 파라미터 바인딩)
public class PageCondition {

    public static final int DEFAULT_SIZE = 20;
    /** 한 번에 최대 100건: 큰 값을 허용하면 대량 조회로 서버·DB 가 느려질 수 있다 (DoS 방지) */
    public static final int MAX_SIZE = 100;
    private static final int MAX_PAGE = 100_000;

    @Min(1) // 1 미만 거부
    @Max(MAX_PAGE) // 비정상적으로 큰 페이지 번호 거부 (OFFSET 이 커지면 DB 가 느려짐)
    private int page = 1;

    @Min(1)
    @Max(MAX_SIZE)
    private int size = DEFAULT_SIZE;

    /**
     * 메소드명 : getOffset
     * 하는 일  : 건너뛸 행 수 = (page - 1) × size
     * @return OFFSET 값 (예: page 3, size 20 → 40)
     */
    public long getOffset() {
        // long 으로 변환 후 곱하기: int 끼리 곱하면 값이 커질 때 범위를 넘어 음수가 될 수 있다(오버플로)
        return (long) (page - 1) * size;
    }
}

/* ============================================================================
 * [코드 리뷰] 페이징 조건 공통 부모. 데이터 흐름: 쿼리 파라미터 page·size → @Valid → XML LIMIT/OFFSET.
 * - TODO:[개선안] 데이터가 수백만 건 이상이면 OFFSET 방식이 느려진다 → 키 기반(no-offset) 페이징 검토.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) LIMIT / OFFSET : "OFFSET 개를 건너뛰고 LIMIT 개를 가져온다". 3페이지(20건씩) = 40개 건너뛰고 20개.
 * 2) 오버플로 : int 최대값(약 21억)을 넘으면 음수가 된다. 큰 수 계산은 long 으로 바꾼 뒤 계산한다.
 * ============================================================================
 */
