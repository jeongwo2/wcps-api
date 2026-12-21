package com.ruda.wcp.module.mywork.workitem.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.platform.approval.dto.response.ApprovalResponse;

/** 내 결재·처리함 응답 DTO 모음. 결재 엔진 상태(PROGRESS)는 화면 용어(PENDING)로 바꿔 내려준다. */
public final class WorkItemResponses {

    private WorkItemResponses() {
    }

    /** 결재 엔진 상태 -> 화면 상태. PROGRESS=PENDING, 그 외는 그대로. */
    public static String toViewStatus(String engineStatus) {
        return "PROGRESS".equals(engineStatus) ? "PENDING" : engineStatus;
    }

    /** 탭별 건수 배지 */
    public record Summary(long approval, long task, long request) {
    }

    /** 목록 1행 */
    public record ListItem(Long workItemId, String bizType, String resourceType, String title, String drafterName,
            String status, String urgentYn, String docNo, Integer currStepNo, Integer totStepCnt, Long version,
            LocalDateTime requestedAt) {
        public static ListItem from(CamelHashMap row) {
            return new ListItem(row.getLong("aprvDocId"), row.getString("aprvTypeCode"), row.getString("resourceType"),
                    row.getString("title"), row.getString("drafterName"), toViewStatus(row.getString("statusCode")),
                    row.getString("urgentYn"), row.getString("docNo"), row.getInt("currStepNo", 0),
                    row.getInt("totStepCnt", 0), row.getLong("version", 0L), row.getLocalDateTime("createdAt"));
        }
    }

    /** 상세: 결재 문서(결재선·의견 포함) + 내가 지금 처리할 수 있는지 */
    public record Detail(ApprovalResponse document, boolean actionable) {
    }

    /** 단건 처리 결과 */
    public record ActionResult(Long workItemId, String status, Long version) {
    }

    /** 일괄 처리 건별 결과. result: SUCCESS / FAILED */
    public record BatchItem(Long workItemId, String result, String code, String message) {
    }

    /** 일괄 처리 요약 */
    public record BatchResult(int total, int success, int failed, List<BatchItem> results) {
    }
}
