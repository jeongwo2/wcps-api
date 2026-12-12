package com.ruda.wcp.module.system.application.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 시스템 1건 (목록·상세·등록·수정 응답 공통).
 * version 은 수정 요청에 그대로 돌려보내는 낙관적 잠금 값(updated_at)이다.
 *
 * @param sysId     시스템 PK (메뉴관리 경로 /api/access/systems/{sysId}/menus 값)
 * @param sysCode   시스템 코드
 * @param sysNm     시스템명
 * @param sysDesc   시스템 설명
 * @param domainUrl 대표 접속 URL
 * @param useYn     사용 여부(Y/N)
 * @param createdAt 최초 등록 일시
 * @param createdBy 최초 등록자
 * @param updatedAt 최종 수정 일시
 * @param updatedBy 최종 수정자
 * @param version   낙관적 잠금 값(= updatedAt)
 */
public record SystemResponse(
        Long sysId,
        String sysCode,
        String sysNm,
        String sysDesc,
        String domainUrl,
        String useYn,
        LocalDateTime createdAt,
        String createdBy,
        LocalDateTime updatedAt,
        String updatedBy,
        LocalDateTime version) {

    /** 조회 결과(CamelHashMap) → 응답. 키는 ApplicationMapper.xml 컬럼의 camelCase. */
    public static SystemResponse from(CamelHashMap row) {
        LocalDateTime updatedAt = row.getLocalDateTime("updatedAt");
        return new SystemResponse(
                row.getLong("sysId"),
                row.getString("sysCode"),
                row.getString("sysNm"),
                row.getString("sysDesc"),
                row.getString("domainUrl"),
                row.getString("useYn"),
                row.getLocalDateTime("createdAt"),
                row.getString("createdBy"),
                updatedAt,
                row.getString("updatedBy"),
                updatedAt);
    }
}
