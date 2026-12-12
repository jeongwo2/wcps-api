package com.ruda.wcp.module.operation.log.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.MaskingUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.operation.log.dto.response.PersonalAccessLogResponse
 * 프로그램 목적: 개인정보 접근 이력 1건 응답. IP 는 서버에서 마스킹한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record PersonalAccessLogResponse(
        Long id,
        LocalDateTime accessedAt,
        String accessor,
        String targetType,
        String targetId,
        String actionCode,
        String purpose,
        String menuName,
        String result,
        String ip) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(PersonalAccessLogResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static PersonalAccessLogResponse from(CamelHashMap row) {
        return new PersonalAccessLogResponse(
                row.getLong("indvdlInqId"),
                row.getLocalDateTime("createdAt"),
                row.getString("accessorLoginId"),
                row.getString("targetType"),
                row.getString("targetId"),
                row.getString("actionCode"),
                row.getString("inqPurposeDesc"),
                row.getString("menuNm"),
                row.getString("resultCode"),
                MaskingUtils.maskIp(row.getString("connectIp")));
    }
}
