/**
 * 공통관리(COMMON ADMIN) 백엔드 모듈 맵. 메뉴 구조도(10대 분류) ↔ 패키지 ↔ 백킹 테이블 ↔ 상태.
 * <p>
 * 상태 범례: ✅ 구현 완료 · 🟡 테이블 있으나 미구현(구현 가능) · ❌ 백킹 테이블 없음(DDL 승인 필요)
 * <ul>
 *  <li>1. 사용자·조직(UOM): system.user ✅ · system.organization ✅ · operation.accesslog(접속이력) ·
 *      system.position ✅(tb_position) · system.orgchange ❌ · system.assignment ❌ ·
 *      access.usergroup ✅(tb_user_group·member·auth) · 그룹별 권한부여(AMM_MAP_GRP)=access.usergroup ✅</li>
 *  <li>2. 권한·메뉴(AMM): access.role ✅ · access.menu ✅ · access.programapi 🟡 · access.userrole ✅ ·
 *      권한변경이력=access.userrole(tb_user_author_his) ✅ · access.accesscontrol(접근통제) 🟡</li>
 *  <li>3. 기준정보(CIM): system.application ✅ · system.configuration 🟡 · system.securitypolicy 🟡 ·
 *      master.commoncode ✅ · master.message 🟡 · master.category ❌ · master.calendar ❌ · master.masterhistory ❌</li>
 *  <li>4. 소통·공유(CSM): board.notice ❌ · board.post ❌ · master.filepolicy 🟡 · platform.file 🟡 · platform.notification 🟡</li>
 *  <li>5. 운영·감사(OAM): operation.accesslog 🟡 · operation.personaldatalog 🟡 · operation.errorlog 🟡 ·
 *      operation.batch ❌ · operation.statistics 🟡 · operation.backup ❌</li>
 *  <li>6. 나의 업무(MYW): mywork.dashboard 🟡 · mywork.schedule ❌ · mywork.profile 🟡</li>
 *  <li>7. 승인·결재(APR): platform.approval ✅</li>
 *  <li>8. 소통·알림(CMN): board.notice/post ❌ · platform.notification(알림함) 🟡</li>
 *  <li>9. 자료·문서(DOC): document.library 🟡 · document.shared 🟡/❌</li>
 *  <li>10. 기준정보 조회(CDV): directory.employee ✅(재사용) · directory.codelookup ✅(재사용)</li>
 * </ul>
 * 각 하위 패키지의 package-info 에 메뉴코드·목적·매핑 테이블·[확인 필요]를 기재한다.
 * 클래스(controller/service/mapper/dto/model)는 🟡(테이블 있음) 모듈부터 단계적으로 추가한다.
 */
package com.ruda.wcp.module;
