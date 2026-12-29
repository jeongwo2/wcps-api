package com.ruda.wcp.module.master.securitypolicy.service;

import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.JsonUtils;
import com.ruda.wcp.module.master.securitypolicy.SecurityPolicyErrorCode;
import com.ruda.wcp.module.master.securitypolicy.dto.request.SecurityPolicyUpdateRequest;
import com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyResponse;
import com.ruda.wcp.module.master.securitypolicy.mapper.SecurityPolicyMapper;
import com.ruda.wcp.module.master.securitypolicy.model.SecurityPolicy;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.audit.HistoryMapper;
import com.ruda.wcp.global.audit.HistoryRecorder;
import com.ruda.wcp.module.system.application.service.ApplicationService;
import com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyChange;
import com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyImpactCounts;
import com.ruda.wcp.global.util.CamelHashMap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.securitypolicy.service.SecurityPolicyService
 * 프로그램 목적: 로그인·보안 정책 조회·수정
 *  - 업무 설명: 최고관리자만 접근한다. 이 값은 저장만 하며 로그인·세션 처리에 자동 반영하는 연결은 별도 승인 후 진행한다.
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
public class SecurityPolicyService {

    private final SecurityPolicyMapper securityPolicyMapper;
    private final AdministratorChecker administratorChecker;
    private final ApplicationService applicationService;
    private final HistoryRecorder historyRecorder;
    private final HistoryMapper historyMapper;

    public PageResponse<CamelHashMap> getHistories(Long sysId, PageCondition page) {
        requirePolicyAccess(sysId);
        Long policyId = findPolicy(sysId, false).getPolicyId();
        return PageResponse.ofLoaded(historyMapper.countResourceHistory("SEC_POLICY", policyId, null), page,
                () -> historyMapper.selectResourceHistory("SEC_POLICY", policyId, null, page));
    }

    /**
     * 메소드명 : getPolicy
     * 하는 일  : 현재 보안 정책(비밀번호·잠금 기준 등)을 조회한다. 관리자만 조회할 수 있다.
     * @return 보안 정책
     * @throws BusinessException POLICY_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] SecurityPolicyController.getPolicy
     * </pre>
     */
    public SecurityPolicyResponse getPolicy() {
        return getPolicy(null);
    }

    public SecurityPolicyResponse getPolicy(Long sysId) {
        requirePolicyAccess(sysId);
        return SecurityPolicyResponse.from(findPolicy(sysId, false));
    }

    /** [2 단계] 현재 값과 입력값의 차이만 반환하여 저장 전에 확인할 수 있다. */
    public List<SecurityPolicyChange> preview(Long sysId, SecurityPolicyUpdateRequest request) {
        requirePolicyAccess(sysId);
        return changes(findPolicy(sysId, false), request.toModel());
    }

    /** 변경 예정 정책 기준의 사용자 수 집계(조회 전용, 건수만 반환). */
    public SecurityPolicyImpactCounts impactCounts(Long sysId, SecurityPolicyUpdateRequest request) {
        requirePolicyAccess(sysId);
        CamelHashMap row = securityPolicyMapper.selectImpactCounts(request.getMaxErrCnt());
        return new SecurityPolicyImpactCounts(row.getLong("localUserCnt"), row.getLong("ssoOnlyCnt"),
                row.getLong("lockNextFailCnt"), row.getLong("lockNowCnt"));
    }

    private List<SecurityPolicyChange> changes(SecurityPolicy before, SecurityPolicy after) {
        return List.of(
                new SecurityPolicyChange("maxErrCnt", before.getMaxErrCnt(), after.getMaxErrCnt()),
                new SecurityPolicyChange("sessionTimeoutMin", before.getSessionTimeoutMin(), after.getSessionTimeoutMin()),
                new SecurityPolicyChange("passwordMinLength", before.getPasswordMinLength(), after.getPasswordMinLength()),
                new SecurityPolicyChange("passwordChangeCycle", before.getPasswordChangeCycle(), after.getPasswordChangeCycle()))
                .stream().filter(change -> !Objects.equals(change.previous(), change.proposed())).toList();
    }

    /**
     * 메소드명 : updatePolicy
     * 하는 일  : 보안 정책을 수정한다. 정책은 1건만 존재하므로 PK 없이 갱신하고, 변경 사실은 운영 추적을 위해 로그로 남긴다.
     * @param request 보안 정책 수정 요청
     * @return 수정된 보안 정책
     * @throws BusinessException POLICY_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] SecurityPolicyController.updatePolicy
     * </pre>
     */
    @Transactional
    public SecurityPolicyResponse updatePolicy(SecurityPolicyUpdateRequest request) {
        return updatePolicy(null, request);
    }

    @Transactional
    public SecurityPolicyResponse updatePolicy(Long sysId, SecurityPolicyUpdateRequest request) {
        String loginId = requirePolicyAccess(sysId);
        SecurityPolicy before = findPolicy(sysId, true);
        if (request.getVersion() != null && !request.getVersion().equals(before.getUpdatedAt())) {
            throw new BusinessException(CommonErrorCode.CONFLICT);
        }
        SecurityPolicy policy = request.toModel();
        List<SecurityPolicyChange> changes = changes(before, policy);
        if (changes.isEmpty()) {
            return SecurityPolicyResponse.from(before);
        }
        policy.setPolicyId(before.getPolicyId());
        policy.markUpdatedBy(loginId);
        if (securityPolicyMapper.updatePolicy(policy) == 0) {
            throw new BusinessException(SecurityPolicyErrorCode.POLICY_NOT_FOUND);
        }
        historyRecorder.recordMasterChange("SEC_POLICY", String.valueOf(before.getPolicyId()), "로그인 보안 정책",
                before.getPolicyId(), HistoryRecorder.MASTER_UPDATE, null, JsonUtils.toJson(changes), request.getChangeReason());
        log.info("[보안정책] 수정 완료");
        return SecurityPolicyResponse.from(findPolicy(sysId, false));
    }

    /**
     * 메소드명 : findPolicy
     * 하는 일  : 보안 정책 1건을 조회하고 없으면 예외를 던진다.
     * @return 보안 정책
     * @throws BusinessException POLICY_NOT_FOUND
     * <pre>
     *  [사용처] getPolicy, updatePolicy
     * </pre>
     */
    private String requirePolicyAccess(Long sysId) {
        String actor = administratorChecker.requireAdministrator();
        if (sysId != null) {
            applicationService.requireSystem(sysId);
        }
        return actor;
    }

    private SecurityPolicy findPolicy(Long sysId, boolean lock) {
        return securityPolicyMapper.selectPolicy(sysId, lock)
                .orElseThrow(() -> new BusinessException(SecurityPolicyErrorCode.POLICY_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰] 보안 정책 서비스. 데이터 흐름: 관리자 확인 → 정책 1건 조회·수정.
 * - 이 값은 저장만 한다. 로그인·세션 처리에 자동 반영하는 연결은 별도 승인 후 진행한다. (보안 설정 변경 → SonarQube·ZAP 점검 대상)
 * - TODO:[개선안] 정책 값 반영 연결 시 변경 이력과 즉시 적용 범위를 정의한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 설정 단일 행: 전체에 하나뿐인 설정은 목록이 아니라 1건 조회·수정 API 로 단순하게 다룬다.
 * 2) 저장과 적용 분리: 값을 저장하는 것과 시스템 동작에 반영하는 것은 별도 단계이며 승인이 필요할 수 있다.
 * ============================================================================
 */
