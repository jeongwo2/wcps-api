/**
 * UOM_POS_MGT - 직급·직책 기준 관리 (✅ 구현 완료)
 * <p>
 * 목적: 직급·직책·직무·직군 기준정보(코드·명칭·상위기준·정렬순서·적용기간·적용시스템·사용여부)를 관리한다.
 * <br>테이블: tb_uom_position_standard, tb_uom_position_standard_sys, tb_uom_position_standard_his,
 * tb_cmmn_code_grp, tb_cmmn_code, tb_sys, tb_user
 * <br>구성: controller / service / mapper / dto.request / dto.response / model (기준 예제 module.master.commoncode)
 * <br>API: /api/hr/position/**
 * <br>동시성: 수정·삭제·정렬저장은 updated_at(version) 낙관적 잠금. 인가는 global.security.AdministratorChecker.
 */
package com.ruda.wcp.module.system.position;
