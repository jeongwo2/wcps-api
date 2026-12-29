package com.ruda.wcp.module.auth.service;

import java.util.List;
import java.util.Locale;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.auth.AuthErrorCode;
import com.ruda.wcp.module.auth.dto.request.AccountRequestSearchRequest;
import com.ruda.wcp.module.auth.dto.request.AccountRequestSubmission;
import com.ruda.wcp.module.auth.dto.request.AccountRequestUpdateRequest;
import com.ruda.wcp.module.auth.dto.response.AccountRequestDetailResponse;
import com.ruda.wcp.module.auth.dto.response.AccountRequestListResponse;
import com.ruda.wcp.module.auth.mapper.AccountRequestMapper;
import com.ruda.wcp.module.auth.model.AccountRequest;
import com.ruda.wcp.global.security.AdministratorChecker;
import com.ruda.wcp.global.audit.LogRecorder;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 로그인 전 계정 요청 접수와 관리자 검토 흐름을 처리한다.
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountRequestService {
    private static final String STATUS_REQUESTED = "REQUESTED";
    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    private static final String STATUS_COMPLETED = "COMPLETED";
    private static final String STATUS_REJECTED = "REJECTED";
    private static final int DAILY_EMAIL_REQUEST_LIMIT = 5;
    private static final int CLOSED_REQUEST_RETENTION_DAYS = 90;

    private final AccountRequestMapper mapper;
    private final AdministratorChecker administratorChecker;
    private final LogRecorder logRecorder;

    /**
     * 메소드명 : submit
     * 하는 일 : 미인증 요청을 계정 존재 여부와 무관하게 같은 방식으로 저장한다.
     * @param submission 요청 유형별 최소 확인 정보
     * @throws BusinessException 같은 연락처로 요청 제한을 초과한 경우
     */
    @Transactional
    public void submit(AccountRequestSubmission submission) {
        String email = submission.email().trim().toLowerCase(Locale.ROOT);
        if (mapper.countRecentByEmail(email, DateTimeUtils.now().minusHours(24)) >= DAILY_EMAIL_REQUEST_LIMIT) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_REQUEST_RATE_LIMITED);
        }

        AccountRequest request = new AccountRequest();
        request.setRequestTypeCode(submission.requestTypeCode());
        request.setApplicantName(submission.applicantName().trim());
        request.setLoginId(trimToNull(submission.loginId()));
        request.setDepartmentName(trimToNull(submission.departmentName()));
        request.setEmail(email);
        request.setMobileNo(trimToNull(submission.mobileNo()));
        request.setMessage(trimToNull(submission.message()));
        request.setStatusCode(STATUS_REQUESTED);
        request.markCreatedBy(null);
        mapper.insertRequest(request);
        log.info("[계정신청] 접수 완료: authRequestId={}", request.getAuthRequestId());
    }

    /**
     * 메소드명 : list
     * 하는 일 : 마스킹된 요청 목록을 조회하고 개인정보 접근 이력을 기록한다.
     * @param condition 상태·유형·페이징 조건
     * @param clientIp 접속 클라이언트 IP
     * @return 관리자 요청 목록
     */
    public PageResponse<AccountRequestListResponse> list(AccountRequestSearchRequest condition, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        long total = mapper.countRequests(condition);
        List<AccountRequestListResponse> content = total == 0
                ? List.of()
                : mapper.selectRequests(condition).stream().map(AccountRequestListResponse::from).toList();
        logRecorder.recordPersonalDataAccess(
                loginId, "AUTH_REQUEST", LogRecorder.TARGET_LIST, "VIEW", "계정 요청 목록 조회", clientIp);
        return PageResponse.of(content, total, condition);
    }

    /**
     * 메소드명 : get
     * 하는 일 : 관리자 본인 확인을 거쳐 요청 상세를 반환하고 개인정보 접근 이력을 기록한다.
     * @param authRequestId 요청 ID
     * @param clientIp 접속 클라이언트 IP
     * @return 전체 요청 상세
     * @throws BusinessException 요청이 없는 경우
     */
    public AccountRequestDetailResponse get(Long authRequestId, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        AccountRequest request = find(authRequestId);
        logRecorder.recordPersonalDataAccess(
                loginId, "AUTH_REQUEST", String.valueOf(authRequestId), "VIEW", "계정 요청 본인 확인", clientIp);
        return AccountRequestDetailResponse.from(request);
    }

    /**
     * 메소드명 : update
     * 하는 일 : 미처리 요청의 상태와 관리자 메모를 갱신한다.
     * @param authRequestId 요청 ID
     * @param update 처리 상태·메모
     * @param clientIp 접속 클라이언트 IP
     * @return 갱신된 요청 상세
     * @throws BusinessException 요청이 없거나 이미 처리된 경우
     */
    @Transactional
    public AccountRequestDetailResponse update(
            Long authRequestId, AccountRequestUpdateRequest update, String clientIp) {
        String loginId = administratorChecker.requireAdministrator();
        String currentStatus = mapper.lockRequestStatus(authRequestId);
        if (currentStatus == null) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_REQUEST_NOT_FOUND);
        }
        if (!STATUS_REQUESTED.equals(currentStatus) && !STATUS_IN_PROGRESS.equals(currentStatus)) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_REQUEST_STATUS_INVALID);
        }

        if (mapper.updateRequestStatus(
                authRequestId,
                update.statusCode(),
                trimToNull(update.adminComment()),
                STATUS_COMPLETED.equals(update.statusCode()) || STATUS_REJECTED.equals(update.statusCode())
                        ? loginId
                        : null,
                loginId) == 0) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_REQUEST_STATUS_INVALID);
        }
        logRecorder.recordPersonalDataAccess(
                loginId, "AUTH_REQUEST", String.valueOf(authRequestId), "UPDATE", "계정 요청 처리", clientIp);
        return AccountRequestDetailResponse.from(find(authRequestId));
    }

    /**
     * 메소드명 : purgeExpiredRequests
     * 하는 일 : 완료·반려된 지 90일이 지난 계정 요청의 개인정보를 삭제한다.
     */
    @Scheduled(cron = "0 15 3 * * *", zone = "Asia/Seoul")
    @Transactional
    public void purgeExpiredRequests() {
        mapper.deleteClosedBefore(DateTimeUtils.now().minusDays(CLOSED_REQUEST_RETENTION_DAYS));
        log.info("[계정신청] 보관기간 지난 종결 신청 정리 완료: 보관일수={}", CLOSED_REQUEST_RETENTION_DAYS);
    }

    /**
     * 메소드명 : find
     * 하는 일  : 계정 신청 1건을 조회하고 없으면 예외를 던진다.
     * @param authRequestId 계정 신청 PK
     * @return 계정 신청
     * @throws BusinessException ACCOUNT_REQUEST_NOT_FOUND
     * <pre>
     *  [사용처] 승인·반려 처리
     * </pre>
     */
    private AccountRequest find(Long authRequestId) {
        AccountRequest request = mapper.selectRequest(authRequestId);
        if (request == null) {
            throw new BusinessException(AuthErrorCode.ACCOUNT_REQUEST_NOT_FOUND);
        }
        return request;
    }

    /**
     * 메소드명 : trimToNull
     * 하는 일  : 문자열의 앞뒤 공백을 제거하고, 비어 있으면 null 로 돌려준다(선택 입력 정규화).
     * @param value 입력 문자열
     * @return 정리된 문자열 또는 null
     * <pre>
     *  [사용처] 계정 신청 저장
     * </pre>
     */
    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
