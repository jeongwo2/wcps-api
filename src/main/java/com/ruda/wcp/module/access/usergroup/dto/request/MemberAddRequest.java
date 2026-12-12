package com.ruda.wcp.module.access.usergroup.dto.request;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import com.ruda.wcp.global.validation.UpperSnakeCode;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.MemberAddRequest
 * 프로그램 목적: 구성원 일괄 추가 요청(여러 사용자 + 역할·적용기간 + 변경 사유).
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@Setter
public class MemberAddRequest {

    /** 추가 대상 (1~200건) */
    @NotEmpty
    @Size(max = 200)
    @Valid
    private List<Member> members;

    @NotBlank
    @Size(max = 500)
    private String changeReason;

    /** 추가 대상 1건. */
    @Getter
    @Setter
    public static class Member {

        @NotNull
        @Positive
        private Long userId;

        /** 그룹 내 역할 코드 (OWNER/MANAGER/MEMBER) */
        @UpperSnakeCode
        @Size(max = 20)
        private String groupRoleCode;

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate validFrom;

        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
        private LocalDate validTo;
    }
}
