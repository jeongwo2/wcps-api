package com.ruda.wcp.module.adminportal.ops.dto;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import com.ruda.wcp.global.validation.YesNo;

/**
 * Q&A 답변·첨부파일 관리·배치 실행 이력 입출력 모음. 같은 화면 묶음에서만 쓰는 값이라 한 파일에 둔다.
 * 요청에는 상태·감사 값을 두지 않는다(서버가 정한다). 응답은 Mapper 의 CamelHashMap 결과를 from() 으로 변환한다.
 */
public final class OpsDtos {

    private OpsDtos() {
    }

    /** LIKE 패턴 만들기: 소문자 + %·_·백슬래시 이스케이프. 검색어가 없으면 null. */
    static String likePattern(String keyword) {
        return com.ruda.wcp.global.util.StringUtils.toLikePattern(keyword);
    }

    // ------------------------------------------------------------------ Q&A

    /** 문의 검색 조건: 상태·검색어(제목·내용·문의자). */
    @Getter
    @Setter
    public static class InquirySearch extends PageCondition {
        @Pattern(regexp = "^$|RECEIVED|IN_PROGRESS|ANSWERED|CANCELED")
        private String status;

        @Size(max = 50)
        private String keyword;

    /**
     * 메소드명 : getStatus
     * 하는 일  : Status 값을 돌려준다.
     * @return String
     */
        public String getStatus() {
            return StringUtils.trimToNull(status);
        }

        public String getKeywordPattern() {
            return likePattern(keyword);
        }
    }

    /** 답변 입력. */
    public record Answer(@NotBlank @Size(max = 2000) String answer) {
    }

    /** 문의 응답. 목록에서는 body·answer 를 비우고 상세에서만 채운다. */
    public record Inquiry(Long id, String type, String title, String body, String status, String screenCode, String requesterName,
            String answer, LocalDateTime answeredAt, String answeredBy, LocalDateTime createdAt) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(OpsDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @param detail 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Inquiry from(CamelHashMap row, boolean detail) {
            return new Inquiry(row.getLong("inquiryId"), row.getString("typeCode"), row.getString("title"),
                    detail ? row.getString("body") : null, row.getString("statusCode"), row.getString("relatedScreenCode"),
                    row.getString("requesterName"), detail ? row.getString("answerBody") : null, row.getLocalDateTime("answeredAt"),
                    detail ? row.getString("answeredBy") : null, row.getLocalDateTime("createdAt"));
        }
    }

    // ------------------------------------------------------------------ 첨부파일

    /** 파일 검색 조건: 삭제 여부(Y/N)·대상 유형·파일명 검색어. */
    @Getter
    @Setter
    public static class FileSearch extends PageCondition {
        @Pattern(regexp = "^$|Y|N")
        private String deleted;

        @Pattern(regexp = "^$|[A-Z0-9_]{1,50}")
        private String refType;

        @Size(max = 50)
        private String keyword;

    /**
     * 메소드명 : getDeleted
     * 하는 일  : Deleted 값을 돌려준다.
     * @return String
     */
        public String getDeleted() {
            return StringUtils.trimToNull(deleted);
        }

        public String getRefType() {
            return StringUtils.trimToNull(refType);
        }

        public String getKeywordPattern() {
            return likePattern(keyword);
        }
    }

    /** 파일 응답. 저장 경로·저장 키는 노출하지 않는다. */
    public record FileItem(Long id, String name, String extension, long size, String mimeType, String status, boolean deleted,
            String refType, String refId, String createdBy, LocalDateTime createdAt) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(OpsDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static FileItem from(CamelHashMap row) {
            return new FileItem(row.getLong("fileId"), row.getString("orgnlFileNm"), row.getString("fileExtn"),
                    row.getLong("fileSzCnt", 0L), row.getString("mimeType"), row.getString("fileStatusCode"),
                    YesNo.Y.equals(row.getString("delYn")), row.getString("refType"), row.getString("refId"),
                    row.getString("createdBy"), row.getLocalDateTime("createdAt"));
        }
    }

    /** 유형별·확장자별 사용 현황 1행. */
    public record FileUsage(String key, long count, long bytes) {
    }

    /** 첨부파일 저장 현황: 사용 중 건수·삭제 건수·사용 중 총 용량, 대상 유형별·확장자별 사용량. */
    public record FileStats(long activeCount, long deletedCount, long activeBytes, List<FileUsage> byRefType, List<FileUsage> byExtension) {
    }

    // ------------------------------------------------------------------ 배치 실행 이력

    /** 실행 이력 검색 조건: 배치 작업·상태. */
    @Getter
    @Setter
    public static class RunSearch extends PageCondition {
        @Positive
        private Long jobId;

        @Pattern(regexp = "^$|SUCCESS|FAILED|RUNNING|RETRY_REQUESTED")
        private String status;

    /**
     * 메소드명 : getStatus
     * 하는 일  : Status 값을 돌려준다.
     * @return String
     */
        public String getStatus() {
            return StringUtils.trimToNull(status);
        }
    }

    /** 실행 이력 응답. retryRequested 는 이 건에 대한 재처리 요청이 이미 있는지 여부. */
    public record Run(Long id, Long jobId, String jobName, String status, LocalDateTime startedAt, LocalDateTime finishedAt,
            String message, Long retryOfRunId, boolean retryRequested) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(OpsDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Run from(CamelHashMap row) {
            return new Run(row.getLong("runId"), row.getLong("jobId"), row.getString("jobName"), row.getString("statusCode"),
                    row.getLocalDateTime("startedAt"), row.getLocalDateTime("finishedAt"), row.getString("message"),
                    row.getLong("retryOfRunId"), row.getInt("retryCount", 0) > 0);
        }
    }
}
