/**
 * AMM_MAP_USR, AMM_HIST_CHG - 권한별 사원 및 권한 변경 이력.
 * <p>
 * 구성: controller / service / mapper / dto.request / dto.response / model
 * <br>테이블: tb_user_author, tb_user_author_his, tb_sys, tb_author_grp, tb_user, tb_dept
 * <br>API: /api/access/users/{userId}/authorities/**, /api/access/user-authority-copies,
 * /api/access/users/authorities/export
 * <br>SQL: resources/mapper/access/userrole/UserAuthorityMapper.xml
 */
package com.ruda.wcp.module.access.userrole;
