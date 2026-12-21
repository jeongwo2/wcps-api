package com.ruda.wcp.module.system.userleave.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.module.system.userleave.model.UserLeave;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import com.ruda.wcp.module.system.userleave.LeavePatterns;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.userleave.dto.request.LeaveSaveRequest
 * 프로그램 목적: 휴직·복직·퇴사 신청 등록 요청
 *  - 업무 설명: 신청 상태·승인자 등 처리 정보는 요청으로 받지 않는다(서버가 설정).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.17  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class LeaveSaveRequest {

    @NotBlank
    @Size(max = 50)
    private String loginId; // 대상 사원의 로그인 ID (tb_user.login_id)

    @NotBlank
    @Pattern(regexp = LeavePatterns.TYPE)
    private String leaveTypeCode;

    @Pattern(regexp = "^[A-Z_]{1,30}$")
    private String reasonCode; // 휴직·퇴사 사유 코드

    @Size(max = 500)
    private String reasonDetail;

    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate; // 휴직 시작일 / 복직일 / 퇴사일

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate; // 휴직 종료 예정일(휴직만)

    /** 사원 ID 는 서버가 로그인 ID 로 조회한 값을 넣는다. 상태는 서비스가 정한다. */
    public UserLeave toModel(Long userId, String statusCode, LocalDate normalizedEndDate) {
        UserLeave leave = new UserLeave();
        leave.setUserId(userId);
        leave.setLeaveTypeCode(leaveTypeCode);
        leave.setReasonCode(reasonCode);
        leave.setReasonDetail(reasonDetail);
        leave.setStartDate(startDate);
        leave.setEndDate(normalizedEndDate);
        leave.setStatusCode(statusCode);
        return leave;
    }
}
