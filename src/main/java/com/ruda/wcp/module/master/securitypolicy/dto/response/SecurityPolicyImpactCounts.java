package com.ruda.wcp.module.master.securitypolicy.dto.response;

/**
 * 보안 정책 영향 미리보기의 사용자 수 집계(건수만 반환, 개인 식별 정보 없음).
 * 즉시 만료·활성 세션 수는 비밀번호 변경일·세션 저장소가 없어 제공하지 않는다.
 *
 * @param localUserCnt 비밀번호로 로그인하는 사용 중 계정 수
 * @param ssoOnlyCnt 비밀번호가 없는(SSO 전용) 사용 중 계정 수
 * @param lockNextFailCnt 변경된 실패 허용 횟수 기준 다음 실패 시 잠기는 계정 수(현재 오류 횟수 = 허용 횟수 - 1)
 * @param lockNowCnt 변경된 실패 허용 횟수 기준 이미 한도에 도달한 잠금 전 계정 수
 */
public record SecurityPolicyImpactCounts(long localUserCnt, long ssoOnlyCnt, long lockNextFailCnt, long lockNowCnt) {}
