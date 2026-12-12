package com.ruda.wcp.module.adminportal.ops.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.adminportal.AdminPortalErrorCode;
import com.ruda.wcp.module.adminportal.ops.dto.OpsDtos;
import com.ruda.wcp.module.adminportal.ops.mapper.AdminOpsMapper;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.ops.service.InquiryAdminService
 * 프로그램 목적: 관리자 포털 "Q&A 관리" — 사용자가 등록한 문의(tb_inquiry)를 조회하고 처리 시작·답변 등록을 한다.
 *  - 업무 설명: 문의 상태는 접수(RECEIVED) → 처리 중(IN_PROGRESS) → 답변 완료(ANSWERED)로 진행한다. 사용자가 취소한 문의(CANCELED)는 처리할 수 없다.
 *               답변 완료 후에도 답변을 고쳐 다시 저장할 수 있다. 사용자의 문의 등록·수정·취소는 기존 문의 기능(InquiryService)이 맡는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 문의 목록·상세(최고관리자)  2) 처리 시작  3) 답변 등록·수정
 * 코딩 순서 : ① 최고관리자 확인 → ② 상태 행 잠금 조회 → ③ 상태 규칙 검사 → ④ 조건부 UPDATE
 *  - 책임      : 문의 답변 운영 규칙 (SQL 은 AdminOpsMapper)
 *  - 허용 의존 : global, shared.auth, module.adminportal 내부
 * -----------------------------------------------------------------------
 * 변경이력 (최근 중요 3건)
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Service // 업무 로직 Bean
@RequiredArgsConstructor // final 필드 생성자 주입
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional
public class InquiryAdminService {

    private static final String STATUS_RECEIVED = "RECEIVED";
    private static final String STATUS_CANCELED = "CANCELED";

    private final AdminOpsMapper mapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getInquiries
     * 하는 일  : 문의 목록(접수·처리 중이 위, 최근순)을 상태·검색어로 조회한다. 본문·답변은 상세에서만 내려 준다.
     * <pre>[사용처] AdminOpsController.getInquiries</pre>
     */
    public PageResponse<OpsDtos.Inquiry> getInquiries(OpsDtos.InquirySearch condition) {
        administratorChecker.requireAdministrator();
        long total = mapper.countInquiries(condition);
        if (total == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        return PageResponse.of(mapper.selectInquiries(condition).stream().map(row -> OpsDtos.Inquiry.from(row, false)).toList(), total, condition);
    }

    /**
     * 메소드명 : getInquiry
     * 하는 일  : 문의 상세(본문·답변 포함)를 반환한다.
     * @throws BusinessException ADP_007 없음
     * <pre>[사용처] AdminOpsController.getInquiry</pre>
     */
    public OpsDtos.Inquiry getInquiry(Long inquiryId) {
        administratorChecker.requireAdministrator();
        return OpsDtos.Inquiry.from(find(inquiryId), true);
    }

    /**
     * 메소드명 : startProcessing
     * 하는 일  : 접수된 문의를 처리 중으로 바꾼다.
     * @throws BusinessException ADP_007 없음, ADP_009 접수 상태가 아님
     * <pre>[사용처] AdminOpsController.startInquiry</pre>
     */
    @Transactional
    public OpsDtos.Inquiry startProcessing(Long inquiryId) {
        String loginId = administratorChecker.requireAdministrator();
        String status = mapper.lockInquiryStatus(inquiryId);
        if (status == null) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        if (!STATUS_RECEIVED.equals(status) || mapper.startInquiry(inquiryId, loginId) == 0) {
            throw new BusinessException(AdminPortalErrorCode.INQUIRY_STATUS_INVALID);
        }
        return OpsDtos.Inquiry.from(find(inquiryId), true);
    }

    /**
     * 메소드명 : answer
     * 하는 일  : 답변을 등록(또는 수정)하고 답변 완료로 만든다. 답변자·답변 일시는 서버가 기록한다.
     * @throws BusinessException ADP_007 없음, ADP_008 취소된 문의
     * <pre>[사용처] AdminOpsController.answerInquiry</pre>
     */
    @Transactional
    public OpsDtos.Inquiry answer(Long inquiryId, OpsDtos.Answer request) {
        String loginId = administratorChecker.requireAdministrator();
        String status = mapper.lockInquiryStatus(inquiryId);
        if (status == null) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        if (STATUS_CANCELED.equals(status) || mapper.answerInquiry(inquiryId, request.answer().trim(), loginId) == 0) {
            throw new BusinessException(AdminPortalErrorCode.INQUIRY_NOT_ANSWERABLE);
        }
        return OpsDtos.Inquiry.from(find(inquiryId), true);
    }

    /**
     * 메소드명 : find
     * 하는 일  : 문의 1건을 조회하고 없으면 예외를 던진다.
     * @param inquiryId 문의 PK
     * @return 문의 행
     * @throws BusinessException CONTENT_NOT_FOUND
     * <pre>
     *  [사용처] 문의 답변·상태 변경
     * </pre>
     */
    private CamelHashMap find(Long inquiryId) {
        CamelHashMap row = mapper.selectInquiry(inquiryId);
        if (row == null) {
            throw new BusinessException(AdminPortalErrorCode.CONTENT_NOT_FOUND);
        }
        return row;
    }
}

/* ============================================================================
 * [코드 리뷰] Q&A 관리 서비스. 데이터 흐름: Controller → 최고관리자 확인 → 상태 잠금 조회 → 상태 규칙 → 조건부 UPDATE → 상세 응답.
 * - 보안 관련: 서버 인가, 답변자·시각을 서버가 기록(조작 방지), DB CHECK 제약(답변 완료=답변 필수)과 일치 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 답변 등록 시 문의자에게 알림(tb_ntcn_his)을 보내는 연계는 알림 발송 기능과 함께 구현한다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 조건부 UPDATE: WHERE 에 현재 상태 조건을 넣으면 동시에 두 관리자가 처리해도 한 번만 바뀐다. 영향 행이 0 이면 충돌로 본다.
 * 2) DB 제약과 서비스 규칙의 일치: tb_inquiry 의 CHECK 는 "답변 완료일 때만 답변 컬럼이 채워진다"를 강제한다. 서비스도 같은 규칙을 따라야 오류가 나지 않는다.
 * ============================================================================
 */
