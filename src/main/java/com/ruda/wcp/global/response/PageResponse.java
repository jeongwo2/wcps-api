package com.ruda.wcp.global.response;

import java.util.List;
import java.util.function.Supplier;

import com.ruda.wcp.global.request.PageCondition;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.response.PageResponse
 * 프로그램 목적: 목록 조회 결과를 "현재 페이지 데이터 + 페이징 정보" 형태로 통일해, 화면 페이징 컴포넌트가 그대로 쓰게 한다.
 *  - 업무 설명: { content: [...], totalCount: 125, page: 1, size: 20, totalPages: 7 }
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 목록 + 페이징 정보 보관  2) 전체 페이지 수 계산
 * 코딩 순서 : ① record 필드 → ② of() 에서 totalPages 계산
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 *
 * @param content    현재 페이지 데이터
 * @param totalCount 전체 건수
 * @param page       현재 페이지(1부터)
 * @param size       페이지 크기
 * @param totalPages 전체 페이지 수
 */
public record PageResponse<T>(List<T> content, long totalCount, int page, int size, int totalPages) {

    /**
     * 메소드명 : of
     * 하는 일  : 목록·전체 건수·검색 조건으로 페이징 응답 생성
     * @param content    현재 페이지 목록
     * @param totalCount 전체 건수 (COUNT 쿼리 결과)
     * @param condition  요청 페이지·크기
     * @return 페이징 응답
     */
    public static <T> PageResponse<T> of(List<T> content, long totalCount, PageCondition condition) {
        int size = condition.getSize();
        // 올림 나눗셈: 125건 / 20 = 6.25 → 7페이지. (전체 + 크기 - 1) / 크기 로 소수 계산 없이 올림한다
        int totalPages = (int) ((totalCount + size - 1) / size);
        // List.copyOf: 변경 불가 복사본 → 응답 생성 후 원본 목록이 바뀌어도 영향 없음
        return new PageResponse<>(List.copyOf(content), totalCount, condition.getPage(), size, totalPages);
    }

    /**
     * 메소드명 : ofLoaded
     * 하는 일  : 전체 건수가 0 이면 목록 쿼리 없이 빈 페이지를, 1 이상이면 loader 로 목록을 조회해 페이징 응답을 만든다.
     *  - 각 Service 에 반복되던 "count → 0건 조기 반환 → select → of" 흐름을 한곳에 둔다(동작 동일).
     * @param totalCount 전체 건수 (COUNT 쿼리 결과)
     * @param condition  요청 페이지·크기
     * @param loader     목록 조회·변환 (0건이면 호출되지 않는다)
     * @return 페이징 응답
     */
    public static <T> PageResponse<T> ofLoaded(long totalCount, PageCondition condition, Supplier<List<T>> loader) {
        if (totalCount == 0) {
            return of(List.of(), 0, condition);
        }
        return of(loader.get(), totalCount, condition);
    }
}

/* ============================================================================
 * [코드 리뷰] 페이징 응답 공통 형식. 데이터 흐름: Service(count → list) → PageResponse.of → CommonResponse.ok.
 * - [주의] List.copyOf 는 null 원소를 허용하지 않는다 → 목록에 null 을 넣지 않는다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 정수 나눗셈 : Java 에서 125 / 20 = 6 (소수점 버림). 페이지 수처럼 올림이 필요하면 (a + b - 1) / b 공식을 쓴다.
 * 2) 불변 객체(record + copyOf) : 만든 뒤 값이 바뀌지 않아 여러 곳에서 공유해도 안전하다.
 * ============================================================================
 */
