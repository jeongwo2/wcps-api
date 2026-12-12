/**
 * UOM_USR_GRP / AMM_MAP_GRP - 사용자그룹 관리 (✅ 구현 완료, 핵심 3테이블)
 * <p>
 * 목적: 업무·프로젝트 단위 사용자 그룹을 만들고 구성원과 권한그룹 연계를 유효기간 기반으로 관리한다.
 * <br>테이블: tb_user_group, tb_user_group_member, tb_user_group_auth, tb_author_grp, tb_user, tb_dept
 * <br>구성: controller / service / mapper / dto.request / dto.response / model (기준 예제 module.master.commoncode)
 * <br>API: /api/user-groups/**
 * <br>동시성: 그룹 수정·상태변경은 updated_at(version) 낙관적 잠금. 구성원·연계 종료는 valid_to 소프트 종료. 인가는 AdministratorChecker.
 * <br>[확인 필요] 변경이력 조회 API·notifyYn 알림 발송·유효권한 재계산은 미구현(승인/연동 필요). group_type_code·group_role_code·data_scope_code 공통코드 미등록(앱 검증).
 */
package com.ruda.wcp.module.access.usergroup;
