package com.ruda.wcp.global.security;

import java.util.Optional;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.security.CurrentUserProvider
 * 프로그램 목적: 현재 로그인 사용자 정보를 꺼내는 단일 창구. Service 가 HTTP·보안 객체에 직접 의존하지 않게 한다.
 *  - 업무 설명: 감사 컬럼(created_by, updated_by), 개인정보 접근 이력 등에 로그인 ID 를 기록할 때 사용한다.
 *  - 사용 위치 : getLoginId  → 업무 Service(CommonCodeService·NoticeService·ApprovalService·InquiryService 등)와 AuthController,
 *                              AdministratorChecker (미인증이면 401 로 중단해야 하는 곳)
 *                findLoginId → SysLogInterceptor, HistoryRecorder (미인증이어도 계속 진행해야 하는 곳)
 *  - 동작 방식 : SecurityContextHolder(요청 스레드의 인증 정보) → 익명 토큰 제외 → authentication.getName() = 로그인 ID
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 로그인 ID 조회  2) 미인증·익명 사용자 차단(401)
 * 코딩 순서 : ① SecurityContext 에서 인증 정보 조회 → ② 인증 여부 확인 → ③ 사용자 이름 반환
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * 2026.11.12  WCPS    findLoginId 추가
 * ============================================================================
 * 인증 방식(세션/JWT)이 바뀌어도 이 클래스만 수정하면 된다. 테스트에서는 이 Bean 을 Mock 으로 바꿔 사용자를 지정한다.
 */
@Component // Spring Bean 등록 → Service 에서 생성자 주입으로 사용
public class CurrentUserProvider {

    /**
     * 메소드명 : getLoginId
     * 하는 일  : 로그인 사용자 ID 반환
     * @return 로그인 ID
     * @throws BusinessException COM_401 미인증·익명 사용자
     * <pre>
     *  [사용처] 각 업무 Service 의 등록·수정 (markCreatedBy / markUpdatedBy), AdministratorChecker.requireAdministrator
     * </pre>
     */
    public String getLoginId() {
        // [변경 2026.11.12] 인증 판정 로직을 findLoginId 한 곳으로 통합 (중복 제거)
        return findLoginId().orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED));
    }

    /**
     * 메소드명 : findLoginId
     * 하는 일  : 로그인 사용자 ID 를 Optional 로 반환 (미인증·익명이면 빈 값, 예외 없음)
     * @return 로그인 ID 또는 빈 값
     * <pre>
     *  [사용처] SysLogInterceptor (요청 로그 수행자), HistoryRecorder (변경 이력 수행자)
     * </pre>
     */
    // [변경 2026.11.12] 신규: 시스템 로그처럼 미인증이어도 계속 진행해야 하는 공통 처리용 (예외 대신 빈 값)
    public Optional<String> findLoginId() {
        // SecurityContextHolder: 현재 요청(스레드)의 인증 정보 보관소. Security 필터가 로그인 정보를 넣어 둔다
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        // [주의] 로그인하지 않아도 Spring Security 는 "익명 사용자(anonymousUser)" 인증 객체를 넣는다 → 익명도 반드시 거부
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return Optional.ofNullable(authentication.getName());
    }
}

/* ============================================================================
 * [코드 리뷰] 로그인 사용자 조회 단일 창구. 데이터 흐름: 요청 → Security 필터(인증 저장) → Service → getLoginId() → 감사 컬럼.
 * - TODO:[개선안] 부서·권한 등 사용자 정보가 필요해지면 로그인 사용자 DTO(LoginUser)를 반환하는 메서드를 추가한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) 의존성 역전 : Service 는 "로그인 ID 를 주는 객체"만 알면 된다. 세션·JWT 같은 세부 방식은 이 클래스 안에 숨긴다.
 * 2) instanceof : 객체의 실제 타입을 확인하는 연산자. 여기서는 익명 사용자 인증 객체인지 구분한다.
 * ============================================================================
 */
