package com.ruda.wcp.global.audit;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.handler.MappedInterceptor;

import com.ruda.wcp.global.security.CurrentUserProvider;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.audit.SysLogConfig
 * 프로그램 목적: API 요청 로그 인터셉터(SysLogInterceptor)를 /api/** 경로에 등록한다.
 *  - 사용 위치 : 기동 시 Spring 이 자동 로드 → 이후 모든 /api/** 요청이 SysLogInterceptor 를 거쳐 tb_sys_log 에 기록된다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.12  WCPS    최초작성
 * 2026.11.12  WCPS    global.logging → shared.log 이동 (global ⇄ shared 순환 참조 제거)
 * ============================================================================
 *  - 책임      : SysLogInterceptor 를 /api/** 경로에 등록
 *  - 허용 의존 : global.security, global.audit / module 참조 금지
 *  - 변경 영향 : 요청 로그 적용 경로 (API_PATHS 변경 시 기록 대상이 바뀜)
 */
@Configuration // 설정 Bean (Controller 단위 테스트 @WebMvcTest 에는 로드되지 않아 DB 의존이 생기지 않는다)
public class SysLogConfig {

    /** 기록 대상 경로 (context-path /wcps 이후 기준). actuator·swagger 는 제외된다 */
    private static final String[] API_PATHS = {"/api/**"};

    /**
     * 메소드명 : sysLogInterceptor
     * 하는 일  : MappedInterceptor Bean 으로 등록 → Spring MVC 가 자동으로 경로에 적용
     * @return /api/** 에만 적용되는 인터셉터
     */
    @Bean // MappedInterceptor 타입 Bean 은 HandlerMapping 이 자동 감지
    public MappedInterceptor sysLogInterceptor(LogRecorder logRecorder, CurrentUserProvider currentUserProvider) {
        return new MappedInterceptor(API_PATHS, new SysLogInterceptor(logRecorder, currentUserProvider));
    }
}

/* ============================================================================
 * [코드 리뷰] 인터셉터 등록 설정. 데이터 흐름: 기동 → MappedInterceptor Bean → HandlerMapping 이 /api/** 요청에 적용.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) MappedInterceptor : "경로 + 인터셉터" 묶음. WebMvcConfigurer 를 구현하지 않아도 Bean 으로 등록하면 적용된다.
 * 2) 경로 패턴 : /api/** 는 /api 아래 모든 깊이의 경로와 일치한다.
 * ============================================================================
 */
