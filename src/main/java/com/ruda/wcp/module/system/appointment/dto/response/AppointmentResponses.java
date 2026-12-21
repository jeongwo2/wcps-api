package com.ruda.wcp.module.system.appointment.dto.response;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.system.appointment.ApptStatus;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.dto.response.AppointmentResponses
 * 프로그램 목적: 인사발령 관리 API 응답 record 모음. 조회 결과(CamelHashMap)를 from(...) 으로 변환해 내려준다.
 *  - 보안      : 사번·성명·부서만 노출한다. 연락처 등 개인정보 컬럼은 조회하지 않는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
public final class AppointmentResponses {

    private AppointmentResponses() {
    }

    /** 상태별 건수 (조회 조건의 기간·부서 기준) */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Summary(long reserved, long today, long applied, long canceled, long failed) {
        public static Summary from(CamelHashMap row) {
            return new Summary(row.getLong("reservedCnt", 0L), row.getLong("todayCnt", 0L), row.getLong("appliedCnt", 0L),
                    row.getLong("canceledCnt", 0L), row.getLong("failedCnt", 0L));
        }
    }

    /** 목록 1행. editable = 적용대기 + 수기(LOCAL) 발령 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record ListItem(Long apptId, String apptNo, LocalDate applyDate, String apptType, Long userId, String userNm,
            String empNo, String beforeSummary, String afterSummary, String srcTypeCode, ApptStatus statusCode,
            boolean editable, Integer version) {
        public static ListItem of(CamelHashMap row, String beforeSummary, String afterSummary) {
            ApptStatus status = ApptStatus.fromDbCode(row.getString("statusDbCode"));
            boolean editable = status == ApptStatus.RESERVED && "LOCAL".equals(row.getString("srcTypeCode"));
            return new ListItem(row.getLong("apptId"), row.getString("apptNo"), row.getLocalDate("applyDate"),
                    row.getString("apptType"), row.getLong("userId"), row.getString("userNm"), row.getString("empNo"),
                    beforeSummary, afterSummary, row.getString("srcTypeCode"), status,
                    editable, row.getInt("version", 0));
        }
    }

    /** 상세. 변경 전/후 값과 반영 결과를 모두 담는다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Detail(Long apptId, String apptNo, String apptType, LocalDate applyDate, Long userId, String userNm,
            String empNo, Long beforeDeptId, String beforeDeptNm, String beforePositionCode, String beforeDutyCode,
            Long afterDeptId, String afterDeptNm, String afterPositionCode, String afterDutyCode, String mainYn,
            LocalDate concEndDate, String afterUserStatus, ApptStatus statusCode, String failReason, String srcTypeCode,
            String docNo, String reason, String cancelReason, Long concId, LocalDateTime appliedAt, String appliedBy,
            boolean editable, Integer version) {
        public static Detail from(CamelHashMap row) {
            ApptStatus status = ApptStatus.fromDbCode(row.getString("statusDbCode"));
            boolean editable = status == ApptStatus.RESERVED && "LOCAL".equals(row.getString("srcTypeCode"));
            return new Detail(row.getLong("apptId"), row.getString("apptNo"), row.getString("apptType"),
                    row.getLocalDate("applyDate"), row.getLong("userId"), row.getString("userNm"), row.getString("empNo"),
                    row.getLong("beforeDeptId"), row.getString("beforeDeptNm"), row.getString("beforePositionCode"),
                    row.getString("beforeDutyCode"), row.getLong("afterDeptId"), row.getString("afterDeptNm"),
                    row.getString("afterPositionCode"), row.getString("afterDutyCode"), row.getString("mainYn"),
                    row.getLocalDate("concEndDate"), row.getString("afterUserStatus"), status, row.getString("failReason"),
                    row.getString("srcTypeCode"), row.getString("docNo"), row.getString("reason"),
                    row.getString("cancelReason"), row.getLong("concId"), row.getLocalDateTime("appliedAt"),
                    row.getString("appliedBy"), editable, row.getInt("version", 0));
        }
    }

    /** 등록 결과 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Created(Long apptId, String apptNo, ApptStatus statusCode) {
    }

    /** 수정 결과 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Saved(Long apptId, Integer version) {
    }

    /** 사전 검증 문제 1건 (오류 또는 경고) */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Issue(String code, String field, String message) {
    }

    /** 변경 전/후 미리보기 한 쪽 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record PreviewSide(String deptNm, String positionNm, String dutyNm, String employmentStatus) {
    }

    /** 미리보기: 변경 전 → 변경 후 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Preview(PreviewSide before, PreviewSide after) {
    }

    /** 사전 검증 결과. errors 가 비어 있어야 저장할 수 있다. */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Validation(List<Issue> errors, List<Issue> warnings, Preview preview) {
    }

    /** 일괄 처리 건별 결과. result: SUCCESS / EXCLUDED(대상 아님) / FAILED */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record BulkItem(Long apptId, String apptNo, String result, String reason) {
    }

    /** 일괄 처리 요약 + 건별 결과 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record BulkResult(int total, int success, int excluded, int failed, List<BulkItem> results) {
    }

    /** 겸직 현황 1행 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Concurrent(Long concId, Long userId, String userNm, String empNo, String mainDeptNm, Long deptId,
            String deptNm, String dutyCode, String dutyNm, LocalDate startDate, LocalDate endDate, Long remainDays) {
        /** remainDays: 기준일부터 종료일까지 남은 일수(종료일 없으면 null) */
        public static Concurrent from(CamelHashMap row, LocalDate baseDate) {
            LocalDate end = row.getLocalDate("endDate");
            return new Concurrent(row.getLong("concId"), row.getLong("userId"), row.getString("userNm"),
                    row.getString("empNo"), row.getString("mainDeptNm"), row.getLong("deptId"), row.getString("deptNm"),
                    row.getString("dutyCode"), row.getString("dutyNm"), row.getLocalDate("startDate"),
                    end, end == null ? null : java.time.temporal.ChronoUnit.DAYS.between(baseDate, end));
        }
    }

    /** 대상자 현재 소속 */
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class) // 설계서 계약: JSON 필드는 snake_case
    public record Assignment(Long userId, String userNm, String empNo, Long deptId, String deptNm, String positionCode,
            String positionNm, String dutyCode, String dutyNm, String employmentStatus, String accountUseYn,
            List<Concurrent> concurrents) {
    }
}
