package com.ruda.wcp.module.system.application.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;

/** 시스템 기본 정보와 감사 정보. version은 updated_at 기반 낙관적 잠금 값이다. */
public record SystemDetailResponse(
        Long sysId,
        String sysCode,
        String sysNm,
        String domainUrl,
        String sysDesc,
        String useYn,
        LocalDateTime createdAt,
        String createdBy,
        LocalDateTime updatedAt,
        String updatedBy,
        LocalDateTime version) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(SystemDetailResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static SystemDetailResponse from(CamelHashMap row) {
        LocalDateTime updatedAt = row.getLocalDateTime("updatedAt");
        return new SystemDetailResponse(
                row.getLong("sysId"),
                row.getString("sysCode"),
                row.getString("sysNm"),
                row.getString("domainUrl"),
                row.getString("sysDesc"),
                row.getString("useYn"),
                row.getLocalDateTime("createdAt"),
                row.getString("createdBy"),
                updatedAt,
                row.getString("updatedBy"),
                updatedAt);
    }
}
