package com.ruda.wcp.module.system.appointment;

import java.util.Arrays;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.system.appointment.ApptStatus
 * 프로그램 목적: 발령 상태. 화면·API 값(RESERVED 등)과 DB 저장값(tb_user_transfer.transfer_status_code)을 변환한다.
 *  - 업무 설명: 기존 발령 이력의 PLANNED/DONE 값을 그대로 쓰기 위해 API 값과 DB 값을 분리했다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.13  WCPS    최초작성
 * ============================================================================
 */
@Getter
@RequiredArgsConstructor
public enum ApptStatus {
    RESERVED("PLANNED"), // 적용대기
    APPLIED("DONE"), // 적용완료
    CANCELED("CANCELED"), // 취소
    FAILED("FAILED"); // 적용실패

    private final String dbCode;

    /** DB 저장값 → enum. 알 수 없는 값은 null (조회 응답에서 원문을 그대로 두기 위함) */
    public static ApptStatus fromDbCode(String dbCode) {
        return Arrays.stream(values()).filter(s -> s.dbCode.equals(dbCode)).findFirst().orElse(null);
    }
}
