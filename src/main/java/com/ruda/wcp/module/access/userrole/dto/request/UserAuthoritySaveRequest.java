package com.ruda.wcp.module.access.userrole.dto.request;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.access.userrole.dto.request.UserAuthoritySaveRequest
 * 프로그램 목적: 사용자 1명의 권한(tb_user_author) 변경 목록을 한 번에 저장(부여/기간변경/회수)하기 위한 요청.
 *  - 사용처  : 권한·메뉴 관리 > 권한별 사원 (PUT /api/access/users/{userId}/authorities)
 *  - 업무 설명: 변경 1건마다 action 에 따라 필요한 값이 다르다. 상세한 조건부 필수·중복·기간 검증은 Service 에서 수행한다.
 *               동시성은 '행별 updated_at 낙관적 잠금'으로, UPDATE_PERIOD·REVOKE 는 각 변경의 version(대상 행 updated_at)으로 확인한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.13  WCPS    최초작성 (사용자별 권한 일괄 저장)
 * ============================================================================
 */
@Getter
@Setter
public class UserAuthoritySaveRequest {

    /** 변경 사유 (이력에 저장) */
    @NotNull
    @Size(min = 1, max = 500)
    private String requestReason;

    /** 변경 목록 (최소 1건) */
    @NotEmpty
    @Size(max = 100) // 한 번에 과도한 변경 방지
    @Valid
    private List<Change> changes;

    /** 변경 1건. action 에 따라 사용하는 필드가 다르다(검증은 Service). */
    @Getter
    @Setter
    public static class Change {

        /** 변경 유형 (정의되지 않은 값은 바인딩 단계에서 400) */
        @NotNull
        private AuthorityAction action;

        /** 시스템 PK (GRANT 필수, tb_sys.sys_id 숫자값) */
        @Positive
        private Long sysId;

        /** 권한그룹 PK (GRANT 필수, tb_author_grp.author_grp_id) */
        @Positive
        private Long authorGrpId;

        /** 대상 매핑 PK (UPDATE_PERIOD·REVOKE 필수, tb_user_author.user_author_id) */
        @Positive
        private Long userAuthorId;

        /** 유효 시작일 (GRANT·UPDATE_PERIOD, 선택: 비우면 즉시) */
        private LocalDate validFrom;

        /** 유효 종료일 (GRANT·UPDATE_PERIOD, 선택: 비우면 무기한) */
        private LocalDate validTo;

        /** 대상 행 낙관적 잠금 버전 (UPDATE_PERIOD·REVOKE 필수, 상세의 version = updated_at) */
        private LocalDateTime version;
    }
}
