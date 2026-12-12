package com.ruda.wcp.module.access.program.dto.response;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.program.dto.response.ProgramResponse
 * 프로그램 목적: 프로그램(화면·API·배치) 1건 응답(연결 메뉴 코드, 화면의 API 보안 매핑 포함)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * 2026.11.25  WCPS    유형·업무구분·설명·버튼·배치 명세·API 보안 매핑 추가
 * ============================================================================
 */
public record ProgramResponse(
        Long progId,
        String progCode,
        String progNm,
        String progUrl,
        String httpMethod,
        String menuCode,
        String useYn,
        LocalDateTime updatedAt,
        String progType,
        String bizCd,
        String progDesc,
        List<String> buttons,
        String batchJobId,
        String batchCron,
        String batchDesc,
        String manualRunYn,
        List<ApiMapping> apiMappings) {

    /** 화면에 딸린 백엔드 API 보안 매핑 1행 */
    public record ApiMapping(String method, String path, String action, String auditYn) {
    }

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행과 보안 매핑 행을 응답 DTO(ProgramResponse)로 변환한다. 화면에 필요한 값만 담는다.
     * @param row 프로그램 조회 행
     * @param mappings 이 프로그램의 보안 매핑 행(없으면 빈 목록)
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static ProgramResponse from(CamelHashMap row, List<CamelHashMap> mappings) {
        String buttons = row.getString("btnCodes");
        return new ProgramResponse(row.getLong("progId"), row.getString("progCode"), row.getString("progNm"),
                row.getString("progUrl"), row.getString("httpMethod"), row.getString("menuCode"), row.getString("useYn"),
                row.getLocalDateTime("updatedAt"), row.getString("progTypeCd"), row.getString("bizCd"), row.getString("progDesc"),
                StringUtils.isBlank(buttons) ? List.of() : Arrays.asList(buttons.split(",")),
                row.getString("batchJobId"), row.getString("batchCron"), row.getString("batchDesc"), row.getString("manualRunYn"),
                mappings.stream().map(m -> new ApiMapping(m.getString("httpMethod"), m.getString("apiPath"), m.getString("actionCd"), m.getString("auditYn"))).toList());
    }
}
