/**
 * UOM_LEAVE_MGT - 휴직·퇴사 (인사관리 > 휴직·퇴사)
 * <p>
 * 목적: 사원의 휴직 신청·승인, 복직, 퇴사 처리와 퇴사 사유를 관리한다. 승인하면 사원 상태(tb_user.status_code, 직원 연결 시 tb_employee.status_code)가 바뀐다.
 * <br>메뉴 코드: UOM_LEAVE_MGT (menu_id 1710)
 * <br>테이블: tb_user_leave (신규, V001 / patch CHANGEDDL_2026-11.sql), 승인 시 tb_user·tb_employee 상태 변경, tb_master_change_his(USER) 이력 기록
 * <br>API: /api/system/user-leaves (조회·신청·승인·반려·취소) - 최고관리자 전용
 * <br>구성: controller / service / mapper / dto.request / dto.response / model (기준 예제 module.master.commoncode)
 */
package com.ruda.wcp.module.system.userleave;
