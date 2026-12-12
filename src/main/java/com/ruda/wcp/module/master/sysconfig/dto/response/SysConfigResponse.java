package com.ruda.wcp.module.master.sysconfig.dto.response;

import java.time.LocalDateTime;

import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.master.sysconfig.model.SysConfig;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.sysconfig.dto.response.SysConfigResponse
 * 프로그램 목적: 환경설정 1건 응답. 비밀 설정(secretYn = Y)의 값은 서버에서 마스킹해 내려보낸다
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
public record SysConfigResponse(
        Long configId,
        String configKey,
        String configVal,
        String valueTypeCode,
        String secretYn,
        String configDesc,
        String useYn,
        String updatedBy,
        LocalDateTime updatedAt) {

    /** 비밀 설정 값 대신 내려보내는 표시 문자열. 수정 요청이 이 값 그대로 오면 기존 값을 유지한다 */
    public static final String SECRET_MASK = "********";

    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(SysConfigResponse)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param config 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
    public static SysConfigResponse from(SysConfig config) {
        // [주의] 비밀 설정의 값(환경변수 참조·암호문)도 API 로 내보내지 않는다
        String value = YesNo.Y.equals(config.getSecretYn()) ? SECRET_MASK : config.getConfigVal();
        return new SysConfigResponse(config.getConfigId(), config.getConfigKey(), value, config.getValueTypeCode(),
                config.getSecretYn(), config.getConfigDesc(), config.getUseYn(), config.getUpdatedBy(),
                config.getUpdatedAt());
    }
}
