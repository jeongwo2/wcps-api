package com.ruda.wcp.module.master.securitypolicy.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.module.master.securitypolicy.SecurityPolicyErrorCode;
import com.ruda.wcp.module.master.securitypolicy.dto.request.SecurityPolicyUpdateRequest;
import com.ruda.wcp.module.master.securitypolicy.dto.response.SecurityPolicyResponse;
import com.ruda.wcp.module.master.securitypolicy.mapper.SecurityPolicyMapper;
import com.ruda.wcp.module.master.securitypolicy.model.SecurityPolicy;
import com.ruda.wcp.shared.auth.AdministratorChecker;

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
        administratorChecker.requireAdministrator();
        return SecurityPolicyResponse.from(findPolicy());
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
        String loginId = administratorChecker.requireAdministrator();
        SecurityPolicy policy = request.toModel();
        policy.markUpdatedBy(loginId);
        if (securityPolicyMapper.updatePolicy(policy) == 0) {
            throw new BusinessException(SecurityPolicyErrorCode.POLICY_NOT_FOUND);
        }
        log.info("[보안정책] 수정 완료");
        return SecurityPolicyResponse.from(findPolicy());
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
    private SecurityPolicy findPolicy() {
        return securityPolicyMapper.selectPolicy()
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
