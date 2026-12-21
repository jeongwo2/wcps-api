package com.ruda.wcp.module.content.notice.dto;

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
 * 파일명: com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests
 * 프로그램 목적: 공지사항 관리(CSM_NOTI_MGT) 요청 DTO 묶음. JSON 은 snake_case, 쿼리 DTO 는 setter 별칭으로 snake_case 를 받는다.
 *  - 낙관적 잠금 version 은 대상 행의 updated_at 이다(화면이 읽은 값을 그대로 돌려보낸다).
 *  - 일시는 KST(DB 시각과 같은 기준)로 주고받는다.
 * 주요 기능 : 1) 목록 검색 조건  2) 저장·상태 조치·고정 순서 요청  3) 열람 현황 조건
 * 코딩 순서 : ① 상수 ② 검색 DTO ③ 저장·조치 record
 * 변경이력: 2026.12.15  WCPS    최초작성 (설계서 SDS-CSM_NOTI_MGT v0.1)
 * ============================================================================
 */
public final class NoticeAdminRequests {

    public static final int REASON_MIN = 5;
    public static final int REASON_MAX = 200;
    public static final int MAX_BULK = 100;
    public static final int MAX_TARGETS = 20;
    public static final int PIN_MAX = 5;
    private NoticeAdminRequests() {
    }

    /** 목록 검색 조건. 게시기간은 KST 날짜이며 공지 기간과 하루라도 겹치면 조회된다. */
    @Getter
    @Setter
    public static class NoticeSearch extends PageCondition {
        @Pattern(regexp = "^(ALL|DEPT)$")
        private String scope;
        @Positive
        private Long deptId;
        @Size(max = 30)
        private String categoryNm;
        @Pattern(regexp = "^(POSTING|SCHEDULED|DRAFT|ENDED|HIDDEN|DELETED)$")
        private String status;
        @YesNo
        private String pinned;
        private LocalDate from;
        private LocalDate to;
        @Size(min = 2, max = 100)
        private String keyword;
        private boolean includeDeleted;
        @Pattern(regexp = "^(publish_from|created_at|view_cnt)$")
        private String sort = "publish_from";

        public void setDept_id(Long v) {
            this.deptId = v;
        }

        public void setCategory_nm(String v) {
            this.categoryNm = v;
        }

        public void setInclude_deleted(boolean v) {
            this.includeDeleted = v;
        }
    }

    /** 열람 현황 조회 조건(명단). */
    @Getter
    @Setter
    public static class ReadSearch extends PageCondition {
        @Positive
        private Long deptId;
        @YesNo
        private String readYn;
        @Size(min = 1, max = 50)
        private String userNm;

        public void setDept_id(Long v) {
            this.deptId = v;
        }

        public void setRead_yn(String v) {
            this.readYn = v;
        }

        public void setUser_nm(String v) {
            this.userNm = v;
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Target(@NotNull @Positive Long deptId, @YesNo String includeSubYn) {
    }

    /** 공지 등록·수정 본문. action=DRAFT 는 제목만, PUBLISH 는 전체 검증한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record NoticeSave(
            @NotNull @Pattern(regexp = "^(DRAFT|PUBLISH)$") String action,
            @NotBlank @Size(max = 100) String title,
            @NotBlank @Size(max = 30) String categoryNm,
            @NotNull @YesNo String urgentYn,
            @Positive Long postDeptId,
            @NotNull @Pattern(regexp = "^(ALL|DEPT)$") String scope,
            @Valid @Size(max = MAX_TARGETS) List<Target> targets,
            LocalDateTime publishFrom, LocalDateTime publishTo,
            @NotNull @YesNo String pinYn, @Min(1) @Max(PIN_MAX) Integer pinOrdr, LocalDateTime pinTo,
            @NotNull @YesNo String notifyYn,
            @Size(max = 20000) String body, @Positive Long fileGrpId, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record IdVersion(@NotNull @Positive Long id, @NotNull LocalDateTime version) {
    }

    /** 상태 일괄 조치(END 게시종료, HIDE 숨김, DELETE 삭제, RESTORE 복구). 건별 결과를 돌려준다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record StatusChange(@NotNull @Pattern(regexp = "^(END|HIDE|DELETE|RESTORE)$") String action, @Size(max = REASON_MAX) String reason,
            @NotEmpty @Size(max = MAX_BULK) @Valid List<IdVersion> items) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PinItem(@NotNull @Positive Long id, @NotNull @YesNo String pinYn, @Min(1) @Max(PIN_MAX) Integer pinOrdr,
            @NotNull LocalDateTime version) {
    }

    /** 고정 순서 저장. 한 건이라도 충돌하면 전체 취소한다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PinSave(@NotEmpty @Size(max = 50) @Valid List<PinItem> items) {
    }

    /** 열람 명단 엑셀 요청. 사유는 개인정보 접근 이력에 남는다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReadExport(@YesNo String readYn, @Positive Long deptId,
            @NotBlank @Size(min = 10, max = REASON_MAX) String reason) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 관리 요청 DTO. Bean Validation 으로 입력을 서버에서 검증한다(길이 상한은 DB 컬럼과 일치).
 * - 데이터 흐름: JSON/쿼리 → DTO 검증(@Valid) → Service. PK·감사 컬럼은 요청으로 받지 않는다(과다 할당 방지).
 * - 개선점: TODO:[개선안] 구분(category_nm)은 공통코드 NOTICE_CAT 으로 검증한다.
 * [초보자 핵심 개념]
 * 1) record: 값만 담는 불변 객체. 생성자·getter 가 자동으로 만들어진다.
 * 2) snake_case 별칭 setter: 쿼리스트링 키(dept_id)를 자바 필드(deptId)에 연결한다.
 * ============================================================================
 */
