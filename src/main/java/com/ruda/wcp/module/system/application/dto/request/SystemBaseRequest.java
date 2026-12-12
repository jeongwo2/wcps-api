package com.ruda.wcp.module.system.application.dto.request;

import org.apache.commons.lang3.StringUtils;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.application.model.System;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.application.dto.request.SystemBaseRequest
 * 프로그램 목적: 시스템 등록 요청(그대로 사용)이자 수정 요청(SystemUpdateRequest)의 공통 항목·검증.
 *  - 업무 설명: PK·감사 컬럼은 요청으로 받지 않는다(과다 할당 방지). 길이 상한은 tb_sys 컬럼 길이와 일치.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (시스템 관리 등록·수정)
 * ============================================================================
 */
@Getter
@Setter
public class SystemBaseRequest {

    @NotBlank
    @Size(max = 20)
    @UpperSnakeCode
    private String sysCode;

    @NotBlank
    @Size(max = 100)
    private String sysNm;

    /** 대표 접속 URL (형식 검증은 Service 에서 http/https 로 확인) */
    @Size(max = 255)
    @Pattern(regexp = "^$|^https?://[^\\s]+$", message = "http 또는 https 주소를 입력해 주세요.")
    private String domainUrl;

    @Size(max = 500)
    private String sysDesc;

    @NotBlank
    @YesNo
    private String useYn;

    /**
     * 메소드명 : toModel
     * 하는 일  : 요청 → DB 모델. 문자열은 앞뒤 공백 제거, 빈 설명·URL 은 null 로 통일
     * @param sysId 시스템 PK (등록은 null, 수정은 URL 경로)
     * @return System 모델 (감사 컬럼은 Service 에서 설정)
     */
    public System toModel(Long sysId) {
        System system = new System();
        system.setSysId(sysId);
        system.setSysCode(StringUtils.trim(sysCode));
        system.setSysNm(StringUtils.trim(sysNm));
        system.setDomainUrl(StringUtils.trimToNull(domainUrl));
        system.setSysDesc(StringUtils.trimToNull(sysDesc));
        system.setUseYn(useYn);
        return system;
    }
}

/* ============================================================================
 * [코드 리뷰] 시스템 등록·수정 공통 요청. 데이터 흐름: JSON → @Valid → toModel → ApplicationMapper.
 * - 과다 할당 방지: sysId·감사 컬럼은 필드로 두지 않아 요청 본문으로 바꿀 수 없다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) @UpperSnakeCode : 코드값을 영문 대문자·숫자·밑줄로 제한해 일관성과 입력 안전성을 확보한다.
 * 2) trimToNull : 공백만 입력한 값을 null 로 바꿔 "값 없음"을 하나로 통일한다.
 * ============================================================================
 */
