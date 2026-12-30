package com.ruda.wcp.module.portal.servicerequest.service;

import java.util.List;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.portal.PortalConstants;
import com.ruda.wcp.module.portal.PortalErrorCode;
import com.ruda.wcp.global.security.LoginUserResolver;
import com.ruda.wcp.module.portal.dto.PortalDtos;
import com.ruda.wcp.module.content.notification.service.AppNotificationSender;
import com.ruda.wcp.module.portal.servicerequest.mapper.ServiceRequestMapper;
import com.ruda.wcp.global.security.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.portal.servicerequest.service.ServiceRequestService
 * 프로그램 목적: IT·총무·인사 등 서비스 신청을 접수하고, 본인 신청 현황·취소를 처리하며 관리자가 처리 결과를 기록한다.
 *  - 업무 설명: 신청은 REQUESTED 로 시작한다. 본인은 접수 상태에서만 취소할 수 있고, 관리자는 처리중·완료·반려로 바꾼다(반려는 사유 필수).
 *               처리하면 신청자에게 알림함 알림을 보낸다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 신청  2) 내 신청 현황  3) 취소  4) 처리 대상 목록(관리자)  5) 처리(관리자)
 * 코딩 순서 : ① 로그인 사용자 → ② 입력 검증 → ③ 행 잠금·상태 검사 → ④ 저장 → ⑤ 알림
 *  - 책임      : 서비스 신청 업무 규칙 (SQL 은 ServiceRequestMapper)
 *  - 변경 영향 : /api/portal/service-requests, tb_svc_request, tb_ntcn_his
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 서비스 신청 업무 서비스
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class ServiceRequestService {

    private final ServiceRequestMapper mapper;
    private final LoginUserResolver userResolver;
    private final AdministratorChecker administratorChecker;
    private final AppNotificationSender inboxService;

    /**
     * 메소드명 : create
     * 하는 일  : 서비스 신청을 접수한다. 신청자·상태는 서버가 정한다(요청으로 받지 않는다).
     * <pre>[사용처] ServiceRequestController.create</pre>
     */
    @Transactional
    public PortalDtos.ServiceRequest create(PortalDtos.ServiceRequestSaveRequest request) {
        CamelHashMap values = new CamelHashMap().set("requesterId", userResolver.requireUserId())
                .set("svcTypeCode", request.type()).set("title", request.title().trim())
                .set("content", request.content().trim()).set("loginId", userResolver.loginId());
        mapper.insert(values);
        return findResponse(values.getLong("svcReqId"));
    }

    /** 내 서비스 신청 목록(최근순). status 가 있으면 해당 상태만. */
    public List<PortalDtos.ServiceRequest> listMine(String status) {
        return mapper.selectMine(userResolver.requireUserId(), StringUtils.trimToNull(status)).stream()
                .map(PortalDtos.ServiceRequest::from).toList();
    }

    /** 본인 신청의 현재 저장값을 조회한다. */
    public PortalDtos.ServiceRequest detailMine(Long svcReqId) {
        CamelHashMap row = mapper.selectMineById(userResolver.requireUserId(), svcReqId);
        if (row == null) throw new BusinessException(PortalErrorCode.SERVICE_NOT_FOUND);
        return PortalDtos.ServiceRequest.from(row);
    }

    /**
     * 메소드명 : cancel
     * 하는 일  : 내 신청을 취소한다. 본인 신청이고 접수(REQUESTED) 상태일 때만 가능하다.
     * @throws BusinessException PTL_002 신청 없음(남의 신청 포함), PTL_003 취소 불가 상태
     * <pre>[사용처] ServiceRequestController.cancel</pre>
     */
    @Transactional
    public void cancel(Long svcReqId) {
        Long userId = userResolver.requireUserId();
        CamelHashMap current = mapper.lockById(svcReqId);
        if (current == null || !userId.equals(current.getLong("requesterId"))) {
            throw new BusinessException(PortalErrorCode.SERVICE_NOT_FOUND); // 남의 신청 존재 여부를 알리지 않는다
        }
        if (mapper.cancel(svcReqId, userId, userResolver.loginId()) == 0) {
            throw new BusinessException(PortalErrorCode.SERVICE_NOT_CANCELABLE);
        }
    }

    /** 처리 대상 신청 목록. 관리자만 조회한다(기본 접수·처리중). */
    public List<PortalDtos.ServiceRequest> listOpen(String status) {
        administratorChecker.requireAdministrator();
        return mapper.selectOpen(StringUtils.trimToNull(status)).stream().map(PortalDtos.ServiceRequest::from).toList();
    }

    /**
     * 메소드명 : decide
     * 하는 일  : 관리자가 신청을 처리중·완료·반려로 바꾸고 신청자에게 알림을 보낸다. 반려는 사유가 필수다.
     * @throws BusinessException PTL_002 신청 없음, PTL_004 처리 불가 상태, PTL_005 반려 사유 없음
     * <pre>[사용처] ServiceRequestController.decide</pre>
     */
    @Transactional
    public PortalDtos.ServiceRequest decide(Long svcReqId, PortalDtos.ServiceDecisionRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        CamelHashMap current = mapper.lockById(svcReqId);
        if (current == null) {
            throw new BusinessException(PortalErrorCode.SERVICE_NOT_FOUND);
        }
        String comment = StringUtils.trimToNull(request.comment());
        if (PortalConstants.SVC_REJECTED.equals(request.status()) && comment == null) {
            throw new BusinessException(PortalErrorCode.COMMENT_REQUIRED);
        }
        if (mapper.decide(svcReqId, request.status(), comment, loginId) == 0) {
            throw new BusinessException(PortalErrorCode.SERVICE_NOT_DECIDABLE);
        }
        notifyRequester(current, request.status(), comment);
        return findResponse(svcReqId);
    }

    /** 저장 직후 DB 값을 다시 읽어 생성·처리 응답을 같은 방식으로 조립한다. */
    private PortalDtos.ServiceRequest findResponse(Long svcReqId) {
        return PortalDtos.ServiceRequest.from(mapper.selectById(svcReqId));
    }

    /** 처리 결과 알림은 신청자의 알림 수신 설정을 확인하는 AppNotificationSender에 맡긴다. */
    private void notifyRequester(CamelHashMap request, String status, String comment) {
        inboxService.notify(request.getLong("requesterId"), PortalConstants.CAT_SERVICE,
                "서비스 신청 처리: " + request.getString("title"), statusMessage(status, comment),
                PortalConstants.PATH_SERVICE);
    }

    /** 알림 본문. 처리 결과와 의견(있으면)을 짧게 알린다. */
    private String statusMessage(String status, String comment) {
        String label = switch (status) {
            case "IN_PROGRESS" -> "처리 중입니다.";
            case "COMPLETED" -> "처리가 완료되었습니다.";
            default -> "반려되었습니다.";
        };
        return comment == null ? label : label + " 의견: " + comment;
    }
}

/* ============================================================================
 * [코드 리뷰] 서비스 신청 서비스. 데이터 흐름: 신청(REQUESTED) → 본인 취소(CANCELED) 또는 관리자 처리(IN_PROGRESS/COMPLETED/REJECTED) → 알림.
 * - 상태 전이는 UPDATE 의 WHERE 상태 조건으로 한 번 더 막아, 동시 처리에서도 잘못된 전이가 일어나지 않는다.
 * - 개선점: 처리자를 관리자 한 단계로 두었다. 담당 부서별 처리자·결재 연계는 후속 범위다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 행 잠금(SELECT ... FOR UPDATE): 같은 신청을 두 사람이 동시에 처리하지 못하게 트랜잭션 동안 행을 잠근다.
 * 2) 404 로 통일: 남의 신청이면 "없음"과 같은 응답을 줘서 다른 사용자의 신청 번호가 존재하는지 알아내지 못하게 한다.
 * ============================================================================
 */
