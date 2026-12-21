package com.ruda.wcp.module.content.board.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.board.dto.BoardAdminResponses
 * 프로그램 목적: 게시판 관리(CSM_BRD_MGT) 응답 DTO 묶음 (snake_case). 작성자 실명은 AuthorUnmask 외에는 내려가지 않는다.
 * 주요 기능 : 1) 목록·상세 행  2) 일괄 조치 결과  3) 실명 확인 응답
 * 코딩 순서 : ① 목록 행 ② 상세 ③ 결과 record
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class BoardAdminResponses {

    private BoardAdminResponses() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BoardRow(Long boardId, String boardCode, String boardNm, String boardTypeCode, String scopeTypeCode, String useYn,
            int sortOrdr, long postCnt, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BoardDetail(Long boardId, String boardCode, String boardNm, String boardTypeCode, String scopeTypeCode, Long ownerDeptId,
            String ownerDeptNm, String description, String useYn, String commentYn, String approvalYn, String attachYn, String fileBizType,
            String anonYn, String secretAllowYn, String pinAllowYn, Integer pinMax, int newDays, String categoryGrpCode, String categoryReqYn,
            String tplTitle, String tplBody, long postCnt, long pinCnt, String ownerScreen, String updatedBy, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AuthorRow(Long authorGrpId, String authorGrpCode, String authorGrpNm, String useYn, String readYn, String writeYn,
            String commentYn, String manageYn) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SaveResult(Long id, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AuthorsResult(int count, LocalDateTime boardVersion) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CountResult(int count) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CodeCheck(boolean available, String reason) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record HistoryItem(Long changeHisId, LocalDateTime createdAt, String createdBy, String actionCode, String beforeVal, String afterVal,
            String changeReason) {
    }

    /** 게시물 목록 1행. authorMasked 는 서버가 마스킹한 문자열(익명 게시판은 '익명'). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PostRow(Long postId, Long boardId, String boardNm, String categoryName, String title, String authorMasked,
            String authorDeptNm, String postDeptNm, String anonYn, String topFixedYn, LocalDateTime createdAt, int viewCnt, long cmtCnt,
            long fileCnt, String statusCode, String dispStatus, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PostSummary(long total, long published, long pending, long rejected, long hidden, long deleted) {
    }

    /** 게시물 상세. body 는 저장된 원문이므로 화면은 텍스트로 표시해야 한다(관리자는 수정 불가). */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record PostDetail(PostRow post, String body, String modReason, String modBy, LocalDateTime modAt, List<HistoryItem> modHistory) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CommentRow(Long commentId, Long postId, String authorMasked, String content, String hideYn, String useYn, String dispStatus,
            LocalDateTime createdAt, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BulkItem(Long id, String result, String code, String message, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BulkResult(int successCnt, int failCnt, List<BulkItem> results) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record AuthorUnmask(String authorNm, String deptNm) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 게시판 관리 응답 DTO. Entity·Map 을 그대로 내보내지 않고 화면용 필드만 담는다.
 * - 데이터 흐름: Mapper 결과(CamelHashMap) → Service 에서 record 로 변환 → CommonResponse 로 응답
 * - 개선점: 작성자 이름은 Service 에서 마스킹한 값만 담는다(authorMasked). 실명은 unmask API 로만 내려간다.
 * [초보자 핵심 개념]
 * 1) DTO: 화면과 주고받는 전용 객체. DB 구조가 바뀌어도 화면 계약을 지킬 수 있다.
 * 2) 마스킹: 개인정보 일부를 가려 보여 주고 필요할 때만 사유를 남기고 확인한다.
 * ============================================================================
 */
