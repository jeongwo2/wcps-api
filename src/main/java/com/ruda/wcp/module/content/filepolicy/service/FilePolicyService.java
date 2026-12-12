package com.ruda.wcp.module.content.filepolicy.service;

import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.filepolicy.FilePolicyErrorCode;
import com.ruda.wcp.module.content.filepolicy.dto.request.FilePolicySaveRequest;
import com.ruda.wcp.module.content.filepolicy.dto.request.FilePolicySearchRequest;
import com.ruda.wcp.module.content.filepolicy.dto.response.FilePolicyResponse;
import com.ruda.wcp.module.content.filepolicy.mapper.FilePolicyMapper;
import com.ruda.wcp.module.content.filepolicy.model.FilePolicy;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.filepolicy.service.FilePolicyService
 * 프로그램 목적: 파일 업로드 정책 조회·등록·수정·삭제
 *  - 업무 설명: 업로드 보안 기준이므로 최고관리자만 접근하고, 서버에서 실행 가능한 확장자는 서버에서도 막는다(화면 검증과 별개).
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
public class FilePolicyService {

    /** 업로드를 허용하면 서버에서 실행될 수 있는 확장자. 어떤 정책에도 넣을 수 없다 */
    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of("exe", "bat", "cmd", "sh", "js", "jsp", "jspx", "php", "html",
            "htm", "dll", "jar", "war", "asp", "aspx", "msi", "vbs", "ps1");

    private final FilePolicyMapper filePolicyMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getPolicies
     * 하는 일  : 파일 정책 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] FilePolicyController.getPolicies
     * </pre>
     */
    public PageResponse<FilePolicyResponse> getPolicies(FilePolicySearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = filePolicyMapper.countPolicyList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<FilePolicyResponse> content = filePolicyMapper.selectPolicyList(condition).stream()
                .map(FilePolicyResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : createPolicy
     * 하는 일  : 파일 정책을 등록한다. 정책 코드 필수·중복과 위험 확장자 여부를 확인한 뒤 정책과 허용 확장자를 함께 저장한다.
     * @param request 정책 등록 요청
     * @return 등록된 정책 요약
     * @throws BusinessException COM_400, POLICY_DUPLICATED, EXTENSION_NOT_ALLOWED, COM_403
     * <pre>
     *  [사용처] FilePolicyController.createPolicy
     * </pre>
     */
    @Transactional
    public FilePolicyResponse createPolicy(FilePolicySaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        if (request.getPolicyCode() == null || request.getPolicyCode().isBlank()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        if (filePolicyMapper.countPolicyByCode(request.getPolicyCode()) > 0) {
            throw new BusinessException(FilePolicyErrorCode.POLICY_DUPLICATED);
        }
        requireSafeExtensions(request.extensionList());
        FilePolicy policy = request.toModel(null);
        policy.markCreatedBy(loginId);
        filePolicyMapper.insertPolicy(policy);
        filePolicyMapper.insertExtensions(policy.getFilePolicyId(), request.extensionList(), loginId);
        log.info("[파일정책] 등록 완료: filePolicyId={}, 허용 확장자={}건", policy.getFilePolicyId(), request.extensionList().size());
        return findSummary(policy.getFilePolicyId());
    }

    /**
     * 메소드명 : updatePolicy
     * 하는 일  : 정책 수정. 허용 확장자는 통째로 교체한다(기존 삭제 후 새 목록 등록). 정책 코드는 변경하지 않는다
     * @throws BusinessException 대상 없음(FPL_001), 실행 가능한 확장자(FPL_003)
     */
    @Transactional
    public FilePolicyResponse updatePolicy(Long filePolicyId, FilePolicySaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findSummary(filePolicyId);
        requireSafeExtensions(request.extensionList());
        FilePolicy policy = request.toModel(filePolicyId);
        policy.markUpdatedBy(loginId);
        filePolicyMapper.updatePolicy(policy);
        filePolicyMapper.deleteExtensions(filePolicyId);
        filePolicyMapper.insertExtensions(filePolicyId, request.extensionList(), loginId);
        return findSummary(filePolicyId);
    }

    /**
     * 메소드명 : deletePolicy
     * 하는 일  : 파일 정책을 삭제한다. FK 가 없는 환경에서도 참조가 남지 않도록 확장자를 먼저 지우고 정책을 지운다.
     * @param filePolicyId 정책 PK
     * @throws BusinessException POLICY_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] FilePolicyController.deletePolicy
     * </pre>
     */
    @Transactional
    public void deletePolicy(Long filePolicyId) {
        administratorChecker.requireAdministrator();
        findSummary(filePolicyId);
        filePolicyMapper.deleteExtensions(filePolicyId); // FK(ON DELETE CASCADE)가 없는 환경에서도 같게 동작하도록 명시 삭제
        filePolicyMapper.deletePolicy(filePolicyId);
        log.info("[파일정책] 삭제 완료: filePolicyId={}", filePolicyId);
    }

    /**
     * 메소드명 : requireSafeExtensions
     * 하는 일  : 허용 확장자에 실행 파일 등 위험 확장자가 있으면 거부한다(시큐어코딩: 파일 업로드 제한).
     * @param extensions 허용 확장자 목록
     * @throws BusinessException EXTENSION_NOT_ALLOWED
     * <pre>
     *  [사용처] createPolicy, updatePolicy
     * </pre>
     */
    private void requireSafeExtensions(List<String> extensions) {
        if (extensions.stream().anyMatch(DANGEROUS_EXTENSIONS::contains)) {
            throw new BusinessException(FilePolicyErrorCode.EXTENSION_NOT_ALLOWED);
        }
    }

    /**
     * 메소드명 : findSummary
     * 하는 일  : 정책 요약(허용 확장자 포함)을 조회해 응답으로 변환한다.
     * @param filePolicyId 정책 PK
     * @return 정책 요약
     * @throws BusinessException POLICY_NOT_FOUND
     * <pre>
     *  [사용처] create·update·delete
     * </pre>
     */
    private FilePolicyResponse findSummary(Long filePolicyId) {
        CamelHashMap row = filePolicyMapper.selectPolicySummary(filePolicyId);
        if (row == null) {
            throw new BusinessException(FilePolicyErrorCode.POLICY_NOT_FOUND);
        }
        return FilePolicyResponse.from(row);
    }
}

/* ============================================================================
 * [코드 리뷰] 파일 업로드 정책 서비스. 데이터 흐름: 관리자 확인 → 정책 코드 중복·위험 확장자 검증 → 정책 저장 → 허용 확장자 교체.
 * - 보안 관련: 실행 가능한 확장자(exe·jsp 등)는 정책에 넣을 수 없다 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 위험 확장자 목록은 업로드 검증(DocumentFileValidator 등)과 같아야 한다. 2곳 이상이면 공통 상수로 올린다(승인 필요).
 *
 * [초보자 핵심 개념 2가지]
 * 1) 확장자 블랙리스트: 서버에서 실행될 수 있는 확장자를 정책에서 원천 차단해 웹쉘 업로드를 막는다.
 * 2) 명시적 연관 삭제: FK(ON DELETE CASCADE)가 없는 환경에서도 같게 동작하도록 자식 행을 먼저 지운다.
 * ============================================================================
 */
