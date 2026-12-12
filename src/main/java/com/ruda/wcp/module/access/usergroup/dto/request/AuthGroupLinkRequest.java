package com.ruda.wcp.module.access.usergroup.dto.request;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.validation.UpperSnakeCode;
import com.ruda.wcp.global.validation.YesNo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.AuthGroupLinkRequest
 * 프로그램 목적: 그룹에 권한그룹을 연계하는 요청(접근범위·기간·사유·알림여부).
 *  - 업무 설명: notifyYn 은 연계 알림 발송 희망 여부. 알림 발송 연동은 미구현(플래그만 수신).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class AuthGroupLinkRequest {

    /** 연계할 권한그룹 ID (tb_author_grp) */
    @NotNull
    @Positive
    private Long authGroupId;

    /** 데이터 범위 코드 (ALL/DEPT/SELF 등) */
    @UpperSnakeCode
    @Size(max = 20)
    private String dataScopeCode;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate validFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate validTo;

    @NotBlank
    @Size(max = 500)
    private String changeReason;

    /** 연계 알림 발송 희망 여부(Y/N). [확인 필요] 알림 발송 연동 미구현 → 현재는 수신만. */
    @YesNo
    private String notifyYn;
}
