package com.ruda.wcp.module.system.appointment.dto.request;

import java.time.LocalDate;

import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.request.PageCondition;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* 겸직 현황 탭 조회 조건 (기준일 미입력 시 오늘). (2026.12.13 WCPS 최초작성) */
@Getter
@Setter
public class ConcurrentSearchRequest extends PageCondition {

    @Positive
    private Long deptId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate baseDate;

    @Size(max = 50)
    private String keyword;

    // 설계서 계약의 snake_case 쿼리 파라미터 별칭
    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setDept_id(Long value) {
        this.deptId = value;
    }

    @JsonIgnore // JSON 본문은 @JsonNaming 이 처리하므로 쿼리 파라미터 별칭은 Jackson 에서 제외
    public void setBase_date(LocalDate value) {
        this.baseDate = value;
    }
}
