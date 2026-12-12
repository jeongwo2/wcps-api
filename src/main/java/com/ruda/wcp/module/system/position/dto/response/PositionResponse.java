package com.ruda.wcp.module.system.position.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruda.wcp.global.util.CamelHashMap;

import com.ruda.wcp.global.util.StringUtils;
import com.ruda.wcp.module.system.position.dto.request.PositionApplyStatus;
import com.ruda.wcp.module.system.position.dto.request.PositionStandardType;
import com.ruda.wcp.module.system.position.model.Position;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.position.dto.response.PositionResponse
 * 프로그램 목적: 직급·직책 기준 목록·상세·등록·수정 결과를 화면에 돌려줄 데이터 구조. DB 모델 대신 필요한 항목만 내보낸다.
 *  - 업무 설명: 적용시스템은 콤마 문자열을 목록으로 분해해 내보낸다. 적용상태는 기준일 대비 파생값. version = updatedAt(낙관적 잠금).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 응답 항목 정의  2) DB 모델 + 기준일 → 응답 변환(of)
 * 코딩 순서 : ① 화면 표시 항목 확인 → ② record 필드 → ③ of() 변환(구분 라벨·적용시스템 분해·적용상태 산출)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
public record PositionResponse(
        @JsonProperty("id") Long positionId,
        @JsonProperty("type") String stdTypeCode,
        String stdTypeNm,
        @JsonProperty("code") String posCode,
        @JsonProperty("name") String posNm,
        @JsonProperty("name_en") String posNmEn,
        @JsonProperty("parent_id") Long parentPosId,
        @JsonProperty("parent_name") String parentPosNm,
        @JsonProperty("sort_order") Integer sortOrdr,
        @JsonProperty("valid_from") LocalDate validFrom,
        @JsonProperty("valid_to") LocalDate validTo,
        @JsonProperty("system_codes") List<String> applySysCodes,
        @JsonProperty("apply_status") String applyStatus,
        @JsonProperty("use_yn") String useYn,
        String remark,
        String updatedBy,
        LocalDateTime updatedAt,
        Long version,
        boolean draft,
        @JsonProperty("change_reason") String changeReason) {

    /**
     * 메소드명 : of
     * 하는 일  : DB 모델 + 기준일 → 응답 DTO 변환 (구분 라벨, 적용시스템 분해, 적용상태 산출)
     * @param position DB 조회 결과
     * @param baseDate 적용상태 판정 기준일
     * @return 응답 DTO
     */
    public static PositionResponse of(Position position, LocalDate baseDate) {
        return new PositionResponse(
                position.getPositionId(),
                position.getStdTypeCode(),
                labelOf(position.getStdTypeCode()),
                position.getPosCode(),
                position.getPosNm(),
                position.getPosNmEn(),
                position.getParentPosId(),
                position.getParentPosNm(),
                position.getSortOrdr(),
                position.getValidFrom(),
                position.getValidTo(),
                StringUtils.splitToList(position.getApplySysCodes(), ","),
                position.isDraft() ? "DRAFT" : applyStatus(position.getValidFrom(), position.getValidTo(), baseDate).name(),
                position.getUseYn(),
                position.getRemark(),
                position.getUpdatedBy(),
                position.getUpdatedAt(),
                position.getVersion(), position.isDraft(), position.getChangeReason());
    }

    /** 조인 결과는 공통 CamelHashMap으로 받고 화면 응답 DTO로 변환한다. */
    public static PositionResponse from(CamelHashMap row, List<String> systems, LocalDate date) {
        String type = row.getString("stdTypeCode");
        boolean draft = "DRAFT".equals(row.getString("applyStatusCode"));
        return new PositionResponse(row.getLong("positionId"), type, labelOf(type),
                row.getString("posCode"), row.getString("posNm"), row.getString("posNmEn"),
                row.getLong("parentPosId"), row.getString("parentPosNm"), row.getInteger("sortOrdr"),
                row.getLocalDate("validFrom"), row.getLocalDate("validTo"), List.copyOf(systems),
                draft ? "DRAFT" : applyStatus(row.getLocalDate("validFrom"), row.getLocalDate("validTo"), date).name(),
                row.getString("useYn"), row.getString("remark"), row.getString("updatedBy"),
                row.getLocalDateTime("updatedAt"), row.getLong("version"), draft, row.getString("updatedReason"));
    }

    /** 구분 코드 → 화면 라벨 (알 수 없는 값은 코드 그대로). */
    private static String labelOf(String stdTypeCode) {
        if (stdTypeCode == null) {
            return null;
        }
        try {
            return PositionStandardType.valueOf(stdTypeCode).getLabel();
        } catch (IllegalArgumentException e) {
            return stdTypeCode;
        }
    }

    /** 기준일 대비 적용상태 산출 (시작·종료일 NULL 은 각각 과거·미래로 간주). */
    private static PositionApplyStatus applyStatus(LocalDate from, LocalDate to, LocalDate baseDate) {
        if (from != null && baseDate.isBefore(from)) {
            return PositionApplyStatus.UPCOMING;
        }
        if (to != null && baseDate.isAfter(to)) {
            return PositionApplyStatus.EXPIRED;
        }
        return PositionApplyStatus.ACTIVE;
    }
}

/* ============================================================================
 * [코드 리뷰] 응답 DTO. 데이터 흐름: Mapper → Position → of(모델, 기준일) → JSON.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 파생값 산출 : 적용상태는 저장하지 않고 기준일 비교로 계산한다(중복·불일치 방지).
 * 2) 저장형↔표시형 변환 : DB 는 콤마 문자열, 화면은 목록. 응답 변환 한곳에서만 분해한다.
 * ============================================================================
 */
