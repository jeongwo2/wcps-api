package com.ruda.wcp.module.master.sysconfig.service;

import java.util.List;
import java.util.regex.Pattern;

import org.springframework.stereotype.Service;
import com.ruda.wcp.module.system.application.service.ApplicationService;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.AvailabilityResponse;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.master.sysconfig.SysConfigErrorCode;
import com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSaveRequest;
import com.ruda.wcp.module.master.sysconfig.dto.request.SysConfigSearchRequest;
import com.ruda.wcp.module.master.sysconfig.dto.response.SysConfigResponse;
import com.ruda.wcp.module.master.sysconfig.mapper.SysConfigMapper;
import com.ruda.wcp.module.master.sysconfig.model.SysConfig;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.sysconfig.service.SysConfigService
 * 프로그램 목적: 시스템 환경설정 조회·등록·수정·삭제
 *  - 업무 설명: 시스템 동작에 영향을 주므로 모든 요청에 최고관리자 확인을 요구한다. 비밀 설정은 평문 저장을 막는다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SysConfigService {

    private static final Pattern NUMBER_VALUE = Pattern.compile("^-?\\d{1,12}$");
    // [주의] 비밀 설정이 평문으로 저장되면 DB 유출 시 그대로 노출된다 → 환경변수 참조 또는 Jasypt ENC(...) 만 허용
    private static final Pattern SECRET_REFERENCE = Pattern.compile("^(\\$\\{WCP_[A-Z0-9_]+\\}|ENC\\(.+\\))$");

    private final SysConfigMapper sysConfigMapper;
    private final ApplicationService applicationService;
    private final CurrentUserProvider currentUserProvider;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getConfigs
     * 하는 일  : 시스템 설정 목록을 검색·페이징 조회한다. 비밀 설정 값은 응답에서 가려진다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] SysConfigController.getConfigs
     * </pre>
     */
    public PageResponse<SysConfigResponse> getConfigs(SysConfigSearchRequest condition) {
        return getConfigs(null, condition);
    }

    public PageResponse<SysConfigResponse> getConfigs(Long sysId, SysConfigSearchRequest condition) {
        requireConfigAccess(sysId);
        long totalCount = sysConfigMapper.countConfigList(condition, sysId);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<SysConfigResponse> content = sysConfigMapper.selectConfigList(condition, sysId).stream()
                .map(SysConfigResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : createConfig
     * 하는 일  : 시스템 설정을 등록한다. 설정 키 중복과 값 형식(타입·비밀 여부)을 확인한다.
     * @param request 설정 등록 요청
     * @return 등록된 설정
     * @throws BusinessException CONFIG_DUPLICATED, 값 형식 오류, COM_403
     * <pre>
     *  [사용처] SysConfigController.createConfig
     * </pre>
     */
    @Transactional
    public SysConfigResponse createConfig(SysConfigSaveRequest request) {
        return createConfig(null, request);
    }

    @Transactional
    public SysConfigResponse createConfig(Long sysId, SysConfigSaveRequest request) {
        String loginId = requireConfigAccess(sysId);
        if (sysConfigMapper.countConfigByKey(request.getConfigKey(), sysId) > 0) {
            throw new BusinessException(SysConfigErrorCode.CONFIG_DUPLICATED);
        }
        validateValue(request.getValueTypeCode(), request.getSecretYn(), request.getConfigVal());
        SysConfig config = request.toModel(null);
        config.setSysId(sysId);
        config.markCreatedBy(loginId);
        sysConfigMapper.insertConfig(config);
        log.info("[시스템설정] 등록 완료: configId={}, valueType={}", config.getConfigId(), request.getValueTypeCode());   // [주의] 설정 값은 비밀일 수 있어 기록하지 않는다
        return SysConfigResponse.from(findConfig(sysId, config.getConfigId()));
    }

    /**
     * 메소드명 : updateConfig
     * 하는 일  : 환경설정 수정. 비밀 설정은 마스킹 값(********)이 그대로 오면 기존 값을 유지한다. 설정 키는 변경하지 않는다
     * @throws BusinessException 대상 없음(SCF_001), 값 규칙 위반(SCF_003)
     */
    @Transactional
    public SysConfigResponse updateConfig(Long configId, SysConfigSaveRequest request) {
        return updateConfig(null, configId, request);
    }

    @Transactional
    public SysConfigResponse updateConfig(Long sysId, Long configId, SysConfigSaveRequest request) {
        String loginId = requireConfigAccess(sysId);
        SysConfig current = sysConfigMapper.lockConfig(configId, sysId)
                .orElseThrow(() -> new BusinessException(SysConfigErrorCode.CONFIG_NOT_FOUND));
        if (request.getVersion() != null && !request.getVersion().equals(current.getUpdatedAt())) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        SysConfig config = request.toModel(configId);
        config.setConfigKey(current.getConfigKey());
        config.setSysId(sysId);
        if (YesNo.Y.equals(current.getSecretYn()) && SysConfigResponse.SECRET_MASK.equals(request.getConfigVal())) {
            config.setConfigVal(current.getConfigVal());
        }
        validateValue(config.getValueTypeCode(), config.getSecretYn(), config.getConfigVal());
        config.markUpdatedBy(loginId);
        sysConfigMapper.updateConfig(config);
        return SysConfigResponse.from(findConfig(sysId, configId));
    }

    /**
     * 메소드명 : deleteConfig
     * 하는 일  : 시스템 설정을 삭제한다. 삭제된 행이 없으면 대상이 없는 것으로 본다.
     * @param configId 설정 PK
     * @throws BusinessException CONFIG_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] SysConfigController.deleteConfig
     * </pre>
     */
    @Transactional
    public void deleteConfig(Long configId) {
        administratorChecker.requireAdministrator();
        if (sysConfigMapper.deleteConfig(configId) == 0) {
            throw new BusinessException(SysConfigErrorCode.CONFIG_NOT_FOUND);
        }
        log.info("[시스템설정] 삭제 완료: configId={}", configId);
    }

    public SysConfigResponse getConfig(Long sysId, Long configId) {
        requireConfigAccess(sysId);
        return SysConfigResponse.from(findConfig(sysId, configId));
    }

    public AvailabilityResponse checkKey(Long sysId, String configKey) {
        requireConfigAccess(sysId);
        return new AvailabilityResponse(configKey, sysConfigMapper.countConfigByKey(configKey, sysId) == 0);
    }

    private String requireConfigAccess(Long sysId) {
        String actor = administratorChecker.requireAdministrator();
        if (sysId != null) {
            applicationService.requireSystem(sysId);
        }
        return actor;
    }

    /** 값 유형(숫자·Y/N)과 비밀 설정 규칙을 검사한다 */
    private void validateValue(String valueType, String secretYn, String value) {
        boolean invalid = ("NUMBER".equals(valueType) && !NUMBER_VALUE.matcher(value).matches())
                || ("YN".equals(valueType) && !(YesNo.Y.equals(value) || YesNo.N.equals(value)))
                || (YesNo.Y.equals(secretYn) && !SECRET_REFERENCE.matcher(value).matches());
        if (invalid) {
            throw new BusinessException(SysConfigErrorCode.CONFIG_INVALID_VALUE);
        }
    }

    /**
     * 메소드명 : findConfig
     * 하는 일  : 설정 1건을 조회하고 없으면 예외를 던진다.
     * @param configId 설정 PK
     * @return 설정
     * @throws BusinessException CONFIG_NOT_FOUND
     * <pre>
     *  [사용처] create·update 후 응답 조립
     * </pre>
     */
    private SysConfig findConfig(Long sysId, Long configId) {
        return sysConfigMapper.selectConfig(configId, sysId)
                .orElseThrow(() -> new BusinessException(SysConfigErrorCode.CONFIG_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰] 시스템 환경설정 서비스. 데이터 흐름: 관리자 확인 → 값 형식 검증(숫자·Y/N) → 비밀 설정은 환경변수 참조·ENC() 형식만 허용 → 저장.
 * - 보안 관련: 비밀 설정 평문 저장 차단, 응답에서 비밀 값 마스킹 → SonarQube·ZAP 점검 대상.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 비밀값 평문 금지: DB 에는 ${WCP_...} 참조나 ENC(...) 암호문만 허용해 유출 시 피해를 줄인다.
 * 2) 값 유형 검증: 설정 유형(NUMBER·YN 등)에 맞는 값만 저장해 설정 오류로 인한 장애를 막는다.
 * ============================================================================
 */
