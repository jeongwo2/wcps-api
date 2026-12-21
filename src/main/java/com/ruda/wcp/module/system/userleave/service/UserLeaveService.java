package com.ruda.wcp.module.system.userleave.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.system.userleave.LeaveErrorCode;
import com.ruda.wcp.module.system.userleave.LeaveStatus;
import com.ruda.wcp.module.system.userleave.LeaveType;
import com.ruda.wcp.module.system.userleave.dto.request.LeaveSaveRequest;
import com.ruda.wcp.module.system.userleave.dto.request.LeaveSearchRequest;
import com.ruda.wcp.module.system.userleave.dto.response.LeaveResponse;
import com.ruda.wcp.module.system.userleave.mapper.UserLeaveMapper;
import com.ruda.wcp.module.system.userleave.model.UserLeave;
import com.ruda.wcp.shared.auth.AdministratorChecker;
import com.ruda.wcp.shared.history.HistoryRecorder;

import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.service.UserLeaveService
 * 프로그램 목적: 휴직·복직·퇴사 신청 조회·등록과 승인·반려·취소 처리
 *  - 업무 설명: 최고관리자만 접근한다. 승인하면 사원 상태(tb_user.status_code)를 바꾸고 사용자 변경 이력을 남긴다.
 *    상태 전이 규칙은 LeaveType, 처리 상태는 LeaveStatus 에 정의한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserLeaveService {


    private final UserLeaveMapper userLeaveMapper;
    private final AdministratorChecker administratorChecker;
    private final HistoryRecorder historyRecorder;

    /**
     * 메소드명: getLeaves
     * 하는 일: 휴직·퇴사 신청 목록을 신청 최신순으로 조회한다.
     * @param condition 검색 조건(사원명·구분·상태, 페이징)
     * @return 신청 목록 페이지
     */
    public PageResponse<LeaveResponse> getLeaves(LeaveSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = userLeaveMapper.countLeaveList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<LeaveResponse> content = userLeaveMapper.selectLeaveList(condition).stream().map(LeaveResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명: createLeave
     * 하는 일: 휴직·복직·퇴사 신청을 등록한다(상태: 신청). 사원 상태가 해당 구분을 처리할 수 있어야 하고, 대기 중인 신청이 없어야 한다.
     * @param request 신청 요청(사원 로그인 ID, 구분, 사유, 시작일, 종료 예정일)
     * @return 등록된 신청
     * @throws BusinessException 사원 없음, 사원 상태 불일치, 기간 오류, 대기 신청 중복
     */
    @Transactional
    public LeaveResponse createLeave(LeaveSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        LeaveType type = LeaveType.of(request.getLeaveTypeCode())
                .orElseThrow(() -> new BusinessException(LeaveErrorCode.LEAVE_INVALID_TYPE));
        CamelHashMap user = userLeaveMapper.selectUserByLoginId(request.getLoginId())
                .orElseThrow(() -> new BusinessException(LeaveErrorCode.LEAVE_USER_NOT_FOUND));
        Long userId = user.getLong("userId");

        requireProcessableUser(type, user);
        LocalDate endDate = resolveEndDate(type, request);
        if (userLeaveMapper.countPendingByUser(userId) > 0) {
            throw new BusinessException(LeaveErrorCode.LEAVE_PENDING_EXISTS);
        }

        UserLeave leave = request.toModel(userId, LeaveStatus.REQUESTED.name(), endDate);
        leave.markCreatedBy(loginId);
        userLeaveMapper.insertLeave(leave);
        return findLeaveResponse(leave.getLeaveId());
    }

    /**
     * 메소드명: approveLeave
     * 하는 일: 신청을 승인하고 사원 상태를 바꾼다(휴직→ON_LEAVE, 복직→ACTIVE, 퇴사→RETIRED + 계정 사용 중지). 사용자 변경 이력을 남긴다.
     * @param leaveId 신청 ID
     * @return 처리된 신청
     * @throws BusinessException 신청 없음, 이미 처리됨, 현재 사원 상태와 불일치
     */
    @Transactional
    public LeaveResponse approveLeave(Long leaveId) {
        String loginId = administratorChecker.requireAdministrator();
        UserLeave leave = findLeave(leaveId);
        if (!LeaveStatus.REQUESTED.name().equals(leave.getStatusCode())) {
            throw new BusinessException(LeaveErrorCode.LEAVE_NOT_PENDING); // 이미 처리된 건은 사원 상태보다 먼저 거절
        }
        LeaveType type = LeaveType.of(leave.getLeaveTypeCode())
                .orElseThrow(() -> new BusinessException(LeaveErrorCode.LEAVE_INVALID_TYPE));
        CamelHashMap user = userLeaveMapper.selectUserState(leave.getUserId())
                .orElseThrow(() -> new BusinessException(LeaveErrorCode.LEAVE_USER_NOT_FOUND));
        requireProcessableUser(type, user);

        // [1 단계] 신청 상태를 승인으로 바꾼다. 같은 건을 동시에 처리하면 한쪽은 영향 행 0 으로 거절된다.
        decide(leaveId, LeaveStatus.APPROVED, loginId);
        // [2 단계] 승인 결과를 사원 상태에 반영한다. 퇴사는 계정도 사용 중지한다.
        userLeaveMapper.updateUserEmploymentStatus(leave.getUserId(), type.getResultStatus(),
                type.disablesAccount() ? YesNo.N : YesNo.Y, loginId);
        userLeaveMapper.updateEmployeeEmploymentStatus(leave.getUserId(), type.getResultStatus(), loginId); // 직원 연결 사용자만 반영
        // [3 단계] 사용자 변경 이력(인사이력)에 남긴다. 개인정보 값은 넣지 않는다.
        historyRecorder.recordUser(leave.getUserId(), type.name(),
                type.getLabel() + " 승인 (시행일 " + leave.getStartDate() + ")", null);
        return findLeaveResponse(leaveId);
    }

    /**
     * 메소드명: rejectLeave
     * 하는 일: 신청을 반려한다. 사원 상태는 바꾸지 않는다.
     * @param leaveId 신청 ID
     * @return 처리된 신청
     * @throws BusinessException 신청 없음, 이미 처리됨
     */
    @Transactional
    public LeaveResponse rejectLeave(Long leaveId) {
        String loginId = administratorChecker.requireAdministrator();
        findLeave(leaveId);
        decide(leaveId, LeaveStatus.REJECTED, loginId);
        return findLeaveResponse(leaveId);
    }

    /**
     * 메소드명: cancelLeave
     * 하는 일: 신청 상태의 건을 취소한다. 사원 상태는 바꾸지 않는다.
     * @param leaveId 신청 ID
     * @return 처리된 신청
     * @throws BusinessException 신청 없음, 이미 처리됨
     */
    @Transactional
    public LeaveResponse cancelLeave(Long leaveId) {
        String loginId = administratorChecker.requireAdministrator();
        findLeave(leaveId);
        decide(leaveId, LeaveStatus.CANCELED, loginId);
        return findLeaveResponse(leaveId);
    }

    /** 사원이 사용 중이고, 현재 상태가 이 신청 구분을 처리할 수 있는 상태인지 확인한다. */
    private void requireProcessableUser(LeaveType type, CamelHashMap user) {
        boolean usable = YesNo.Y.equals(user.getString("useYn")) && type.allows(user.getString("statusCode"));
        if (!usable) {
            throw new BusinessException(LeaveErrorCode.LEAVE_INVALID_USER_STATUS);
        }
    }

    /** 휴직만 종료 예정일을 받는다(필수, 시작일 이후). 복직·퇴사는 종료 예정일을 저장하지 않는다. */
    private LocalDate resolveEndDate(LeaveType type, LeaveSaveRequest request) {
        if (!type.isPeriodRequired()) {
            return null;
        }
        if (request.getEndDate() == null) {
            throw new BusinessException(LeaveErrorCode.LEAVE_PERIOD_REQUIRED);
        }
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BusinessException(LeaveErrorCode.LEAVE_INVALID_PERIOD);
        }
        return request.getEndDate();
    }

    /** 신청(REQUESTED) 상태의 건만 처리 상태로 바꾼다. 이미 처리된 건이면 오류를 던진다. */
    private void decide(Long leaveId, LeaveStatus toStatus, String loginId) {
        int updated = userLeaveMapper.updateLeaveDecision(leaveId, LeaveStatus.REQUESTED.name(), toStatus.name(), loginId);
        if (updated == 0) {
            throw new BusinessException(LeaveErrorCode.LEAVE_NOT_PENDING);
        }
    }

    /**
     * 메소드명 : findLeave
     * 하는 일  : 휴직·복직 모델 1건을 조회하고 없으면 예외를 던진다(상태 변경에 사용).
     * @param leaveId 휴직 PK
     * @return 휴직 모델
     * @throws BusinessException LEAVE_NOT_FOUND
     * <pre>
     *  [사용처] 휴직 수정·상태 변경
     * </pre>
     */
    private UserLeave findLeave(Long leaveId) {
        return userLeaveMapper.selectLeaveModel(leaveId).orElseThrow(() -> new BusinessException(LeaveErrorCode.LEAVE_NOT_FOUND));
    }

    /**
     * 메소드명 : findLeaveResponse
     * 하는 일  : 휴직 1건을 조회해 응답으로 변환하고 없으면 예외를 던진다.
     * @param leaveId 휴직 PK
     * @return 휴직 응답
     * @throws BusinessException LEAVE_NOT_FOUND
     * <pre>
     *  [사용처] 휴직 등록·수정 후 응답 조립
     * </pre>
     */
    private LeaveResponse findLeaveResponse(Long leaveId) {
        return LeaveResponse.from(userLeaveMapper.selectLeave(leaveId)
                .orElseThrow(() -> new BusinessException(LeaveErrorCode.LEAVE_NOT_FOUND)));
    }

    /*
     * [코드 리뷰]
     * - 기능: 신청 → 승인/반려/취소. 승인 시 사원 상태 전이와 사용자 변경 이력 기록까지 한 트랜잭션으로 처리한다.
     * - 데이터 흐름: Controller → Service(검증·상태 전이) → Mapper(tb_user_leave, tb_user, tb_employee) → HistoryRecorder(tb_master_change_his, target_code USER).
     * - 개선점: TODO:[개선안] 시행일이 미래인 신청은 배치로 시행일에 반영(현재는 승인 즉시 반영). 사유 코드는 공통코드 테이블 연동.
     * [초보자 핵심 개념]
     * 1) 상태 변경 UPDATE 에 현재 상태 조건을 넣으면 동시에 두 번 처리해도 한 번만 성공한다(낙관적 처리).
     * 2) 승인과 사원 상태 변경은 같은 트랜잭션이라 중간에 실패하면 모두 되돌려진다.
     */
}
