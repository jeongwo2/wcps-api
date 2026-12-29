/**
 * 플랫폼 기준 코드 상수(PlatformCodes: 시스템 WCP, 최고관리자 SYS_ADMIN). Java 와 MyBatis XML(PlatformSql.xml)이 같은 값을 쓴다.
 * 공통코드 조회는 CodeProvider(목록·코드명·유효성·캐시), 값 검증은 @CommonCode, 분기용 코드 키는 CodeKeys, 기동 점검은 CodeKeyChecker 를 쓴다.
 * 공통코드 등록·수정 업무는 module.master.commoncode 에 있다.
 */
package com.ruda.wcp.global.code;
