package com.ruda.wcp.module.master.sysconfig.dto.request;

import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.master.sysconfig.model.SysConfig;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSaveRequest
 * 프로그램 목적: 환경설정 등록·수정 요청. 두 요청의 항목이 같아 DTO 하나를 공용한다
 *  - 업무 설명: 수정에서는 설정 키(업무 키)를 바꾸지 않으므로 configKey 는 무시한다. PK 는 URL 경로로 받는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class SysConfigSaveRequest {

    private java.time.LocalDateTime version; // 수정 전 조회한 수정 시각

    @NotBlank
    @Pattern(regexp = "^[A-Z][A-Z0-9_.]*$") // 영문 대문자로 시작, 대문자·숫자·밑줄·점
    @Size(max = 50) // tb_sys_config.config_key
    private String configKey;

    @NotBlank
    @Size(max = 500) // tb_sys_config.config_val
    private String configVal;

    @NotBlank
    @Pattern(regexp = "^(STRING|NUMBER|YN)$")
    private String valueTypeCode;

    @NotBlank
    @YesNo
    private String secretYn;

    @Size(max = 255)
    private String configDesc;

    @NotBlank
    @YesNo
    private String useYn;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 DTO 를 저장용 모델로 변환한다. PK·감사 컬럼은 요청에서 받지 않고 Service 가 채운다.
     * @param configId 입력값
     * @return 저장용 모델
     * <pre>
     *  [사용처] Service 의 등록·수정
     * </pre>
     */
    public SysConfig toModel(Long configId) {
        SysConfig config = new SysConfig();
        config.setConfigId(configId);
        config.setConfigKey(configKey);
        config.setConfigVal(configVal);
        config.setValueTypeCode(valueTypeCode);
        config.setSecretYn(secretYn);
        config.setConfigDesc(configDesc);
        config.setUseYn(useYn);
        return config;
    }
}
