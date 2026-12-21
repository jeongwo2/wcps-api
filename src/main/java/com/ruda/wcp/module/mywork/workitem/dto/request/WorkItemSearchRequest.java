package com.ruda.wcp.module.mywork.workitem.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.util.DateTimeUtils;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * 내 결재·처리함 조회 조건 (GET 쿼리 파라미터).
 * 예) ?roleType=APPROVAL&bizType=ALL&fromDate=2026-11-01&toDate=2026-11-30&status=PENDING&keyword=지급&page=1&size=20
 */
@Getter
@Setter
public class WorkItemSearchRequest extends PageCondition {

    private static final int DEFAULT_PERIOD_DAYS = 30; // 설계서: 요청기간 기본 최근 30일

    /** 역할 탭: APPROVAL(결재대기) / TASK(업무처리, 미구현) / REQUEST(내 요청현황) */
    @Pattern(regexp = "APPROVAL|TASK|REQUEST", message = "roleType 은 APPROVAL, TASK, REQUEST 중 하나입니다.")
    private String roleType = "APPROVAL";

    /** 업무유형: 결재 유형(tb_aprv_doc.aprv_type_code) AUTH/WORK/ETC, ALL 은 전체 */
    @Pattern(regexp = "ALL|AUTH|WORK|ETC", message = "bizType 이 올바르지 않습니다.")
    private String bizType = "ALL";

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;

    /** 처리상태: ALL / PENDING(진행) / APPROVED / REJECTED. SUPPLEMENT(보완요청)는 결재 엔진에 없어 지원하지 않는다. */
    @Pattern(regexp = "ALL|PENDING|APPROVED|REJECTED", message = "status 가 올바르지 않습니다.")
    private String status = "PENDING";

    @Size(max = 100)
    private String keyword;

    /** 시작일 (미입력 시 오늘 - 30일) */
    public LocalDate getEffectiveFrom() {
        return fromDate != null ? fromDate : getEffectiveTo().minusDays(DEFAULT_PERIOD_DAYS);
    }

    /** 종료일 (미입력 시 오늘, Asia/Seoul) */
    public LocalDate getEffectiveTo() {
        return toDate != null ? toDate : DateTimeUtils.today();
    }

    /** 종료일 다음날 - SQL 의 created_at < #{toNext} 로 종료일 하루 전체를 포함한다. */
    public LocalDate getToNext() {
        return getEffectiveTo().plusDays(1);
    }

    /** 결재 엔진 상태 코드. ALL 이면 null(조건 없음), PENDING 은 PROGRESS. */
    public String getStatusDbCode() {
        if (status == null || "ALL".equals(status)) {
            return null;
        }
        return "PENDING".equals(status) ? "PROGRESS" : status;
    }

    public String getBizTypeDbCode() {
        return bizType == null || "ALL".equals(bizType) ? null : bizType;
    }

    public String getKeywordTrimmed() {
        return keyword == null || keyword.isBlank() ? null : keyword.trim();
    }
}
