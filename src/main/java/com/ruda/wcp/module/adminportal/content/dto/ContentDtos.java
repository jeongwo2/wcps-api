package com.ruda.wcp.module.adminportal.content.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruda.wcp.module.adminportal.content.ContentPatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * FAQ·배너/팝업 입출력 모음. 같은 화면 묶음에서만 쓰는 값이라 한 파일에 둔다.
 * 요청에는 사용 여부·조회수·감사 값을 두지 않는다(서버가 정한다). 본문은 일반 텍스트이며 화면은 textContent 로만 표시한다.
 */
public final class ContentDtos {

    private ContentDtos() {
    }

    /** FAQ 검색 조건. 분류와 검색어(질문·답변)를 받는다. 페이지·크기는 PageCondition 에서 상속한다. */
    @Getter
    @Setter
    public static class FaqSearch extends PageCondition {
        @Pattern(regexp = "^$|ACCOUNT|APPROVAL|ATTENDANCE|SYSTEM|ETC")
        private String category;

        @Size(max = 50)
        private String keyword;

        @Pattern(regexp = "popular|recent|accuracy")
        private String sort;

        /** 분류가 비어 있으면 null(전체). */
        public String getCategory() {
            return StringUtils.trimToNull(category);
        }

        /** SQL LIKE 패턴(소문자, %·_ 이스케이프). 검색어가 없으면 null. */
        public String getKeywordPattern() {
            return com.ruda.wcp.global.util.StringUtils.toLikePattern(keyword);
        }
    }

    public record FaqCategory(String category, String codeName, long count) { }

    public record FaqCategories(List<FaqCategory> categories, long totalCount) { }

    public record FaqTop(Long id, String title, String category, int viewCount) { }

    public record FaqSuggestion(Long id, String title, String matchType) { }

    public record FaqSuggestions(List<FaqSuggestion> items, List<String> popularKeywords) { }

    /** FAQ 등록·수정 입력. */
    public record FaqSave(
            @NotNull @Pattern(regexp = "ACCOUNT|APPROVAL|ATTENDANCE|SYSTEM|ETC") String category,
            @NotBlank @Size(max = 200) String question,
            @NotBlank @Size(max = 4000) String answer,
            @Min(0) @Max(9999) Integer sortOrder) {
    }

    /** FAQ 응답. 목록에서는 answer 를 비우고(요약), 상세에서만 채운다. */
    public record Faq(Long id, String category, String question, String answer, int sortOrder, int viewCount, LocalDateTime updatedAt) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(ContentDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @param withAnswer 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Faq from(CamelHashMap row, boolean withAnswer) {
            return new Faq(row.getLong("faqId"), row.getString("categoryCode"), row.getString("question"),
                    withAnswer ? row.getString("answer") : null, row.getInt("sortOrdr", 0), row.getInt("viewCnt", 0),
                    row.getLocalDateTime("updatedAt"));
        }
    }

    /**
     * 배너·팝업 등록·수정 입력. 이동 주소는 앱 내부 경로(/ 로 시작, // 제외) 또는 https 주소만 허용한다(javascript: 등 차단).
     */
    public record BannerSave(
            @NotNull @Pattern(regexp = ContentPatterns.BANNER_TYPE) String type,
            @NotNull @Pattern(regexp = ContentPatterns.BANNER_POSITION) String position,
            @NotBlank @Size(max = 100) String title,
            @Size(max = 500) String content,
            @Size(max = 300) String linkUrl,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @Min(0) @Max(9999) Integer sortOrder) {

        /** 팝업은 팝업 위치, 배너는 배너 위치만 쓸 수 있다. */
        @AssertTrue(message = "유형과 게시 위치가 맞지 않습니다.")
        public boolean isPositionMatched() {
            return type == null || position == null || ("POPUP".equals(type) == "POPUP_CENTER".equals(position));
        }

        /** 시작일은 종료일보다 늦을 수 없다. */
        @AssertTrue(message = "종료일은 시작일보다 빠를 수 없습니다.")
        public boolean isPeriodValid() {
            return startDate == null || endDate == null || !endDate.isBefore(startDate);
        }
    }

    /** 배너·팝업 응답. active 는 오늘 노출 중인지 여부. */
    public record Banner(Long id, String type, String position, String title, String content, String linkUrl,
            LocalDate startDate, LocalDate endDate, int sortOrder, boolean active) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(ContentDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @param today 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Banner from(CamelHashMap row, LocalDate today) {
            LocalDate start = row.getLocalDate("startDate");
            LocalDate end = row.getLocalDate("endDate");
            return new Banner(row.getLong("bannerId"), row.getString("bannerTypeCode"), row.getString("positionCode"),
                    row.getString("title"), row.getString("content"), row.getString("linkUrl"), start, end,
                    row.getInt("sortOrdr", 0), !start.isAfter(today) && !end.isBefore(today));
        }
    }
}
