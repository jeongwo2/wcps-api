package com.ruda.wcp.module.content.board.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.BoardAdminRequests
 * 프로그램 목적: 게시판 관리(CSM_BRD_MGT) 요청 DTO 묶음. JSON 은 snake_case, 쿼리 DTO 는 setter 별칭으로 snake_case 를 받는다.
 *  - 낙관적 잠금 version 은 대상 행의 updated_at 이다(화면이 읽은 값을 그대로 돌려보낸다).
 * 주요 기능 : 1) 게시판 저장 본문  2) 게시물·댓글 조치 요청  3) 목록 검색 조건
 * 코딩 순서 : ① enum·상수 ② 검색 DTO ③ 저장·조치 record
 * 변경이력: 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_BRD_MGT v0.1)
 * ============================================================================
 */
public final class BoardAdminRequests {

    public static final int REASON_MIN = 10;
    public static final int REASON_MAX = 200;
    public static final int MAX_BULK = 100;
    public static final int MAX_AUTHORS = 50;

    private BoardAdminRequests() {
    }

    /** 게시물 조치. 상태표는 PostModerationService 가 가진다. */
    public enum PostAction { HIDE, UNHIDE, DELETE, RESTORE, APPROVE, REJECT, PIN, UNPIN }

    /** 댓글 조치. */
    public enum CommentAction { HIDE, UNHIDE, DELETE, RESTORE }

    /** 게시판 목록 검색 조건. */
    @Getter
    @Setter
    public static class BoardSearch extends PageCondition {
        @Pattern(regexp = "^[A-Z_]{2,20}$")
        private String type;
        @Pattern(regexp = "^(ALL|DEPT)$")
        private String scope;
        @YesNo
        private String useYn;
        @Size(min = 1, max = 50)
        private String keyword;

        public void setUse_yn(String v) {
            this.useYn = v;
        }
    }

    /** 게시물 검색 조건. 기간은 KST 날짜이며 현재 DB의 KST 시각과 같은 기준으로 비교한다. */
    @Getter
    @Setter
    public static class PostSearch extends PageCondition {
        @Positive
        private Long boardId;
        @Positive
        private Long postDeptId;
        @Size(max = 50)
        private String categoryName;
        @Pattern(regexp = "^(PUBLISHED|PENDING|REJECTED|HIDDEN|DELETED)$")
        private String status;
        private boolean hasFile;
        private boolean includeDeleted;
        private LocalDate from;
        private LocalDate to;
        @Pattern(regexp = "^(TITLE|TITLE_BODY|AUTHOR)$")
        private String searchType = "TITLE_BODY";
        @Size(min = 2, max = 100)
        private String keyword;
        @Pattern(regexp = "^(created_at|view_cnt|cmt_cnt)$")
        private String sort = "created_at";

        public void setBoard_id(Long v) {
            this.boardId = v;
        }

        public void setPost_dept_id(Long v) {
            this.postDeptId = v;
        }

        public void setCategory_name(String v) {
            this.categoryName = v;
        }

        public void setHas_file(boolean v) {
            this.hasFile = v;
        }

        public void setInclude_deleted(boolean v) {
            this.includeDeleted = v;
        }

        public void setSearch_type(String v) {
            this.searchType = v;
        }
    }

    /** 역할(권한그룹)별 권한 한 줄. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Author(@NotNull @Positive Long authorGrpId, @YesNo String readYn, @YesNo String writeYn,
            @YesNo String commentYn, @YesNo String manageYn) {
    }

    /** 게시판 등록·수정 본문. 수정은 version 필수, 권한(authors)은 함께 교체한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BoardSave(
            @NotBlank @Pattern(regexp = "^[A-Z][A-Z0-9_]{2,29}$") String boardCode,
            @NotBlank @Size(max = 100) String boardNm,
            @NotBlank @Pattern(regexp = "^[A-Z_]{2,20}$") String boardTypeCode,
            @NotBlank @Pattern(regexp = "^(ALL|DEPT)$") String scopeTypeCode,
            @Positive Long ownerDeptId, @Size(max = 500) String description, @NotNull @YesNo String useYn,
            @NotNull @YesNo String commentYn, @NotNull @YesNo String approvalYn,
            @NotNull @YesNo String attachYn, @Size(max = 30) String fileBizType,
            @NotNull @YesNo String anonYn, @NotNull @YesNo String secretAllowYn,
            @NotNull @YesNo String pinAllowYn, @Min(1) @Max(10) Integer pinMax, @NotNull @Min(0) @Max(30) Integer newDays,
            @Size(max = 50) String categoryGrpCode, @NotNull @YesNo String categoryReqYn,
            @Size(max = 250) String tplTitle, @Size(max = 100000) String tplBody,
            @Valid @Size(max = MAX_AUTHORS) List<Author> authors, @YesNo String forceEmptyYn, LocalDateTime version) {
    }

    /** 권한만 교체. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AuthorsSave(@NotNull @Valid @Size(max = MAX_AUTHORS) List<Author> authors, @YesNo String forceEmptyYn,
            @NotNull LocalDateTime boardVersion) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SortItem(@NotNull @Positive Long id, @NotNull @Min(0) @Max(9999) Integer sortOrdr, @NotNull LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SortSave(@NotEmpty @Size(max = 200) @Valid List<SortItem> items) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record IdVersion(@NotNull @Positive Long id, @NotNull LocalDateTime version) {
    }

    /** 게시물 일괄 조치. HIDE·DELETE·REJECT 는 사유 10~200자 필수(서버가 재검증). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PostStatus(@NotNull PostAction action, @Size(max = REASON_MAX) String reason, @YesNo String notifyYn,
            @NotEmpty @Size(max = MAX_BULK) @Valid List<IdVersion> items) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CommentStatus(@NotNull CommentAction action, @Size(max = REASON_MAX) String reason,
            @NotEmpty @Size(max = MAX_BULK) @Valid List<IdVersion> items) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Reason(@NotBlank @Size(min = REASON_MIN, max = REASON_MAX) String reason) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 게시판 관리 요청 DTO. Bean Validation 으로 입력을 서버에서 검증한다(길이 상한은 DB 컬럼과 일치).
 * - 데이터 흐름: JSON/쿼리 → DTO 검증(@Valid) → Service. PK·감사 컬럼은 요청으로 받지 않는다(과다 할당 방지).
 * - 개선점: TODO:[개선안] 사유 길이 같은 규칙은 공통 검증 어노테이션으로 묶을 수 있다.
 * [초보자 핵심 개념]
 * 1) record: 값만 담는 불변 객체. 생성자·getter 가 자동으로 만들어진다.
 * 2) SnakeCaseStrategy: 자바 camelCase 필드를 JSON snake_case 로 자동 변환한다.
 * ============================================================================
 */
