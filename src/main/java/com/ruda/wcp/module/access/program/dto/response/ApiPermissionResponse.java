package com.ruda.wcp.module.access.program.dto.response;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.dto.response.ApiPermissionResponse
 * 프로그램 목적: 권한그룹의 API 호출 허용 1건. 허용 기록이 없으면 N(차단)으로 내려보낸다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record ApiPermissionResponse(
        Long progId,
        String progCode,
        String progNm,
        String progUrl,
        String httpMethod,
        String accessYn) {

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(ApiPermissionResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static ApiPermissionResponse from(CamelHashMap row) {
        return new ApiPermissionResponse(row.getLong("progId"), row.getString("progCode"), row.getString("progNm"),
                row.getString("progUrl"), row.getString("httpMethod"), row.getString("accessYn"));
    }
}
