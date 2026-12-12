package com.ruda.wcp.module.access.usergroup.dto.request;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.usergroup.dto.request.UserGroupBulkEndRequest
 * 프로그램 목적: 구성원·권한연계의 "일괄 종료" 공통 요청(대상 ID 목록 + 종료일 + 사유). 두 기능이 구조가 같아 하나로 통합한다.
 *  - 업무 설명: 삭제가 아니라 valid_to = endDate 설정(소프트 종료). ids 는 대상 멤버십/연계 PK 목록.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (MemberEndRequest·AuthGroupEndRequest 통합)
 * ============================================================================
 */
@Getter
@Setter
public class UserGroupBulkEndRequest {

    /** 종료 대상 PK 목록 (구성원 또는 연계, 1~200건) */
    @NotEmpty
    @Size(max = 200)
    private List<@Positive Long> ids;

    /** 종료일 (이 날짜로 valid_to 설정) */
    @NotNull
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @NotBlank
    @Size(max = 500)
    private String changeReason;
}
