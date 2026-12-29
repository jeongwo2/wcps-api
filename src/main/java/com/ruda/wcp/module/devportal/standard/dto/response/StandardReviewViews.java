package com.ruda.wcp.module.devportal.standard.dto.response;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;

/* ============================================================================
 * 파일명: StandardReviewViews.java
 * 프로그램 목적: 현재 신청 스키마로 확인할 수 있는 검토 탭 응답을 구성한다.
 * 코딩 순서: 조회 행 → 화면 상태 코드 → 응답 DTO
 * 변경이력: 2026.12.28 검토 목록·상세·상태 요약 DTO 추가
 * ============================================================================
 */
public final class StandardReviewViews {
    private StandardReviewViews() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Row(Long stdRequestId, String reqNo, String standardTypeCode, String proposedNm,
            String proposedEngNm, String requesterNm, Instant submittedAt, String statusCode, String reviewerNm) {

        /** 기존 저장 상태와 담당 여부로 화면의 대기·심사중 코드를 구분한다. */
        public static Row from(CamelHashMap row) {
            Long id = row.getLong("reqId");
            String status = switch (row.getString("statusCode")) {
                case "REQUESTED" -> row.getLong("assigneeId") == null ? "REQ" : "REVIEW";
                case "SUPPLEMENT" -> "SUPP";
                case "APPROVED" -> "APPR";
                case "REJECTED" -> "REJECT";
                default -> row.getString("statusCode");
            };
            return new Row(id, "SR-" + id, row.getString("reqTypeCode"), row.getString("reqName"), row.getString("reqEng"),
                    row.getString("requesterName"), row.getLocalDateTime("createdAt").atZone(DateTimeUtils.ZONE_SEOUL).toInstant(),
                    status, row.getString("reviewerName"));
        }
    }

    public record Detail(Row request, StandardResponses.Request application) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Summary(long waiting, long mine, long supp, long todayDone) {
        public static Summary from(CamelHashMap row) {
            return new Summary(row.getLong("waiting", 0), row.getLong("mine", 0),
                    row.getLong("supp", 0), row.getLong("todayDone", 0));
        }

        @JsonProperty("wait")
        public long waiting() {
            return waiting;
        }
    }
}

/*
 * [코드 리뷰] 화면 상태는 기존 DB 값에서 변환한다. 등록 시각을 최종 제출 시각으로 바꿔 표시하면 재신청 이력이 왜곡된다.
 * [핵심 개념] 1) 담당자 유무는 검토 상태를 구분한다. 2) DB의 로컬 KST 시각은 Instant로 전송한다.
 */
