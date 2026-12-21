package com.ruda.wcp.module.system.appointment;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.ApptType
 * 프로그램 목적: 발령 유형 9종 (tb_user_transfer.transfer_type_code, 공통코드 USER_TRANSFER_TYPE)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
public enum ApptType {
    HIRE, TRANSFER, PROMOTE, DUTY, CONC, CONC_END, LEAVE, RETURN, RESIGN;

    /** 원소속 부서를 바꾸는 유형 (입사·이동) */
    public boolean changesMainDept() {
        return this == HIRE || this == TRANSFER;
    }

    /** 겸직 부서를 다루는 유형 */
    public boolean isConcurrent() {
        return this == CONC || this == CONC_END;
    }

    /** 재직 상태(휴직·복직·퇴사)를 바꾸는 유형 */
    public boolean changesEmployment() {
        return this == LEAVE || this == RETURN || this == RESIGN;
    }
}
