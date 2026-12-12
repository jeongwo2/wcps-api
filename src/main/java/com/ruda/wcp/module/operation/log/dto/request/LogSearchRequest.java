package com.ruda.wcp.module.operation.log.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.UpperSnakeCode;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.dto.request.LogSearchRequest
 * 프로그램 목적: 이력·로그 조회 화면(접속·개인정보 접근·오류·접근 거부·권한 변경)의 공통 검색 조건을 받는다.
 *  - 업무 설명: 화면마다 keyword/code 의 의미만 다르다(접속 이력=로그인 ID/결과, 오류 로그=traceId/조치 상태 등).
 *    조건이 같은 모양이라 DTO 하나를 공용한다. 정렬은 항상 최신순 고정이라 화면 입력을 ORDER BY 에 쓰지 않는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 키워드·코드 조건  2) 조회 기간  3) 페이징(상속)
 * 코딩 순서 : ① PageCondition 상속 → ② 조건 필드·검증 → ③ 종료일 다음 날 계산
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성 (MyBatis XML 이 #{keyword} 등으로 값을 읽을 때 사용)
@Setter // setter 자동 생성 (쿼리 파라미터 → DTO 바인딩)
public class LogSearchRequest extends PageCondition {

    @Size(max = 100) // 과도하게 긴 검색어 차단
    private String keyword;

    @UpperSnakeCode // 결과·행위·처리 상태 코드 (대문자·숫자·밑줄만)
    @Size(max = 20)
    private String code;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;

    /**
     * 메소드명 : getToDateExclusive
     * 하는 일  : 종료일 "다음 날 0시"를 돌려준다. SQL 에서 created_at &lt; 이 값 으로 종료일 하루 전체를 포함시킨다.
     * @return 종료일 + 1일, 종료일이 없으면 null
     */
    public LocalDate getToDateExclusive() {
        return toDate == null ? null : toDate.plusDays(1);
    }
}
