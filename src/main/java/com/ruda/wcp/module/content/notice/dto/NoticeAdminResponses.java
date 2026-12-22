package com.ruda.wcp.module.content.notice.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;

import static com.ruda.wcp.module.content.notice.NoticeCodes.SCOPE_ALL;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.dto.NoticeAdminResponses
 * 프로그램 목적: 공지사항 관리(CSM_NOTI_MGT) 응답 DTO 묶음 (snake_case). 열람 명단의 이름은 마스킹된 값만 담는다.
 * 주요 기능 : 1) 목록·상세 행  2) 일괄 조치 결과  3) 열람 현황
 * 코딩 순서 : ① 목록 행 ② 상세 ③ 결과·열람 record
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
public final class NoticeAdminResponses {

    private NoticeAdminResponses() {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record NoticeRow(Long noticeId, String title, String categoryNm, String urgentYn, String pinYn, Integer pinOrdr, String scope,
            String targetLabel, LocalDateTime publishFrom, LocalDateTime publishTo, String statusCode, String dispStatus, long fileCnt,
            long readCnt, String postDeptNm, String createdBy, LocalDateTime updatedAt, LocalDateTime version) {

        /** 목록·엑셀 조회 결과(CamelHashMap)를 행으로 변환한다. 공개대상 라벨: 전사 / 첫 부서명(+나머지 수) / 부서. */
        public static NoticeRow from(CamelHashMap r) {
            String scope = r.getString("scope");
            int targetCnt = r.getInt("targetCnt", 0);
            String first = r.getString("firstTargetNm");
            String label = SCOPE_ALL.equals(scope) ? "전사" : (first == null ? "부서" : first + (targetCnt > 1 ? "+" + (targetCnt - 1) : ""));
            return new NoticeRow(r.getLong("noticeId"), r.getString("title"), r.getString("categoryNm"), r.getString("urgentYn"),
                    r.getString("pinYn"), r.getInteger("pinOrdr"), scope, label, r.getLocalDateTime("publishFrom"), r.getLocalDateTime("publishTo"),
                    r.getString("statusCode"), r.getString("dispStatus"), r.getLong("fileCnt", 0), r.getLong("readCnt", 0), r.getString("postDeptNm"),
                    r.getString("createdBy"), r.getLocalDateTime("updatedAt"), r.getLocalDateTime("version"));
        }
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TargetRow(Long deptId, String deptNm, String includeSubYn) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record FileRow(Long fileId, String fileNm, long fileSize, String scanStatusCode) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReadStat(long targetCnt, long readCnt, Double readRate) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record NoticeDetail(Long noticeId, String title, String categoryNm, String urgentYn, String pinYn, Integer pinOrdr, LocalDateTime pinTo,
            String scope, Long postDeptId, String postDeptNm, LocalDateTime publishFrom, LocalDateTime publishTo, String statusCode, String dispStatus,
            String notifyYn, LocalDateTime notifiedAt, String body, Long fileGrpId, String modReason, String createdBy, String updatedBy,
            LocalDateTime updatedAt, List<TargetRow> targets, List<FileRow> files, ReadStat readStat, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record NoticeSummary(long total, long posting, long scheduled, long draft, long ended, long hidden) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record SaveResult(Long id, String dispStatus, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BulkItem(Long id, String result, String code, String message, LocalDateTime version) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record BulkResult(int successCnt, int failCnt, List<BulkItem> results) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record CountResult(int count) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record TargetCount(long targetCnt, int deptCnt) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record HistoryItem(Long changeHisId, LocalDateTime createdAt, String createdBy, String actionCode, String beforeVal, String afterVal,
            String changeReason) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DeptRead(String deptNm, long targetCnt, long readCnt, Double readRate) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Reader(String deptNm, String userNmMasked, LocalDateTime firstReadAt) {
    }

    /** 열람 현황: 요약 + 부서별 집계 + 명단(이름 마스킹). 감사자 전용 구분은 미구현이라 명단은 항상 포함된다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record ReadView(ReadStat summary, List<DeptRead> byDept, PageResponse<Reader> readers) {
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 관리 응답 DTO. 목록·상세·열람 현황을 화면용 필드만 담아 내보낸다.
 * - 데이터 흐름: Mapper 결과(CamelHashMap) → Service 에서 record 로 변환 → CommonResponse 로 응답
 * - 개선점: 명단은 이름을 Service 에서 마스킹해 담는다. 실명은 응답에 없다.
 * [초보자 핵심 개념]
 * 1) DTO: 화면과 주고받는 전용 객체. DB 구조가 바뀌어도 화면 계약을 지킬 수 있다.
 * 2) 열람률: 대상 인원 중 한 번이라도 연 사람의 비율이다.
 * ============================================================================
 */
