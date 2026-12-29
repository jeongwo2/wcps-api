package com.ruda.wcp.module.devportal.standard.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 데이터 표준 조회·신청 응답 모음. 같은 화면 묶음에서만 쓰는 읽기 전용 응답이라 한 파일에 두고,
 * 각 응답은 Mapper 의 CamelHashMap 결과를 from() 으로 변환한다.
 */
public final class StandardResponses {

    private StandardResponses() {
    }

    /** 표준 용어(도메인 정보 포함). */
    public record Term(Long id, String name, String eng, String description, String usageNote,
            String domainName, String dataType, Integer dataLength, Integer decimalLen) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(StandardResponses)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Term from(CamelHashMap row) {
            return new Term(row.getLong("termId"), row.getString("termName"), row.getString("termEng"), row.getString("description"),
                    row.getString("usageNote"), row.getString("domainName"), row.getString("dataType"),
                    row.getInteger("dataLength"), row.getInteger("decimalLen"));
        }
    }

    /** 표준 단어. */
    public record Word(Long id, String name, String eng, String abbr, String description) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(StandardResponses)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Word from(CamelHashMap row) {
            return new Word(row.getLong("wordId"), row.getString("wordName"), row.getString("wordEng"), row.getString("abbr"),
                    row.getString("description"));
        }
    }

    /** 표준 도메인. */
    public record Domain(Long id, String name, String dataType, Integer dataLength, Integer decimalLen, String description) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(StandardResponses)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Domain from(CamelHashMap row) {
            return new Domain(row.getLong("domainId"), row.getString("domainName"), row.getString("dataType"),
                    row.getInteger("dataLength"), row.getInteger("decimalLen"), row.getString("description"));
        }
    }

    /** 표준 코드(공통코드 그룹·상세). */
    public record Code(String groupCode, String groupName, String value, String name, Integer sortOrder) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(StandardResponses)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Code from(CamelHashMap row) {
            return new Code(row.getString("codeGrpCode"), row.getString("codeGrpNm"), row.getString("codeVal"),
                    row.getString("codeNm"), row.getInteger("sortOrdr"));
        }
    }

    @com.fasterxml.jackson.databind.annotation.JsonNaming(
            com.fasterxml.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Suggestion(java.util.List<Word> words, java.util.List<String> unknownWords,
            String recommendedAbbr, boolean duplicate) {
    }

    public record RequestSummary(long req, long review, long supp, long appr, long reject, long total) {
    }

    /** 표준 신청. requesterName 은 검토 목록에서만 채워진다. */
    public record Request(Long id, String type, String name, String eng, Long domainId, String dataType, Integer dataLength,
            Integer decimalLen, String description, String status, String reviewComment, String reviewedBy,
            LocalDateTime reviewedAt, Long appliedTermId, LocalDateTime createdAt, String requesterName, Long assigneeId) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(StandardResponses)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Request from(CamelHashMap row) {
            return new Request(row.getLong("reqId"), row.getString("reqTypeCode"), row.getString("reqName"), row.getString("reqEng"),
                    row.getLong("domainId"), row.getString("dataType"), row.getInteger("dataLength"), row.getInteger("decimalLen"),
                    row.getString("description"), row.getString("statusCode"), row.getString("reviewComment"),
                    row.getString("reviewedBy"), row.getLocalDateTime("reviewedAt"), row.getLong("appliedTermId"),
                    row.getLocalDateTime("createdAt"), row.getString("requesterName"), row.getLong("assigneeId"));
        }
    }
}
