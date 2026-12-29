package com.ruda.wcp.module.system.position.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.request.PositionSearchRequest
 * 프로그램 목적: 직급·직책 기준 목록 화면의 검색 조건을 받는다. 페이징(page, size)은 공통 PageCondition 을 상속한다.
 *  - 업무 설명: GET 쿼리 파라미터. 예) /api/hr/position-standards?stdType=GRADE&name=과장&useYn=Y&baseDate=2026-11-13&page=1&size=20
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 구분·코드·명칭·사용여부·적용시스템·적용상태·기준일 조건  2) 정렬(화이트리스트)  3) 페이징(상속)
 * 코딩 순서 : ① PageCondition 상속 → ② 검색 필드·검증 → ③ 정렬 enum 기본값
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter // getter 자동 생성 (MyBatis XML 이 #{name} 등으로 값을 읽음)
@Setter // setter 자동 생성 (쿼리 파라미터 → DTO 바인딩)
public class PositionSearchRequest extends PageCondition {

    /** 구분 (null 이면 전체). enum 이라 정의되지 않은 값은 400 */
    private PositionStandardType stdType;

    /** 코드 (부분 일치) */
    @Size(max = 30)
    private String code;

    /** 명칭 (부분 일치) */
    @Size(max = 100)
    private String name;

    /** 사용 여부 (Y/N) */
    @YesNo
    private String useYn;

    /** 적용 시스템 코드 (해당 시스템을 포함하는 기준만) */
    @UpperSnakeCode
    @Size(max = 20)
    private String systemCode;

    /** 적용 상태 (적용 예정/적용/만료, null 이면 전체) */
    private PositionApplyStatus applyStatus;

    /** 기준일 (적용 상태 판정 기준, null 이면 Service 에서 오늘로 설정) */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) // "2026-11-13" → LocalDate
    private LocalDate baseDate;

    /** 정렬 기준 */
    private PositionSortType sort = PositionSortType.SORT_ORDR;

    // 설계서의 직급·직책 구분을 기존 기준정보 유형으로 변환한다.
    public void setPosition_type(AdminPositionType value) {
        this.stdType = value == null ? null : value.toStandardType();
    }

    public enum AdminPositionType {
        RANK(PositionStandardType.GRADE),
        DUTY(PositionStandardType.POSITION);

        private final PositionStandardType standardType;

        public PositionStandardType toStandardType() {
            return standardType;
        }

        AdminPositionType(PositionStandardType standardType) {
            this.standardType = standardType;
        }
    }

    // Spring MVC 쿼리 바인딩은 Jackson 필드명 설정을 사용하지 않는다.
    public void setType(PositionStandardType value) { this.stdType = value; }
    public void setUse_yn(String value) { this.useYn = value; }
    public void setSystem_code(String value) { this.systemCode = value; }
    public void setBase_date(String value) {
        this.baseDate = value == null || value.isBlank() ? null : LocalDate.parse(value);
    }
    public void setApply_status(PositionApplyStatus value) { this.applyStatus = value; }
}

/* ============================================================================
 * [코드 리뷰] 검색 조건 DTO. 데이터 흐름: 쿼리 파라미터 → DTO(@ModelAttribute) → @Valid → Mapper XML 의 where·order by·limit.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) enum 정렬·구분 화이트리스트 : 화면 입력을 ORDER BY·WHERE 에 그대로 넣지 않고 허용 값만 받는다.
 * 2) 기준일 기본값 : null 허용 후 Service 에서 오늘로 채운다(요청마다 서버 시간 기준으로 일관).
 * ============================================================================
 */
