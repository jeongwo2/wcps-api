/**
 * UOM_USER_MGT - 사용자 통합 관리.
 * <p>
 * 구성: controller / service / mapper / dto.request / dto.response / model
 * <br>테이블: tb_user(직원 연결 employee_id, 직원 아닌 사용자는 자체 프로필), tb_employee, tb_dept, tb_cmmn_code_grp, tb_cmmn_code, tb_user_author, tb_author_grp
 * <br>API: /api/users/**, /api/departments/{deptId}/users (호환 경로: /api/system/**)
 * <br>SQL: resources/mapper/system/user/UserMapper.xml
 */
package com.ruda.wcp.module.system.user;
