package com.ruda.wcp.global.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.config.OpenApiConfig
 * 프로그램 목적: API 문서(Swagger UI)를 업무 그룹(인증·시스템·권한·기준정보·플랫폼·운영·지원)별로 나눠 보여 준다.
 *  - 업무 설명: 활성화 여부는 profile 별 yml 의 springdoc.*.enabled 로 제어한다 (prod 비활성 - API 구조 노출 방지).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 문서 기본 정보  2) 업무 그룹 7개 등록  3) 그룹 생성 공통 메서드
 * 코딩 순서 : ① OpenAPI 기본 정보 Bean → ② URL 접두어별 GroupedOpenApi Bean → ③ 공통 group()
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 */
@Configuration // 설정 클래스: @Bean 메서드 결과를 Bean 으로 등록
public class OpenApiConfig {

    /** 문서 제목·설명·버전. */
    @Bean // Swagger 문서 기본 정보 Bean
    public OpenAPI wcpOpenApi() {
        return new OpenAPI().info(new Info()
                .title("웹 공통 플랫폼 API")
                .description("WCPS 백엔드 REST API")
                .version("v1"));
    }

    @Bean // 문서 그룹: 인증
    public GroupedOpenApi authApi() {
        return group("1-auth", "/api/auth/**");
    }

    @Bean // 문서 그룹: 시스템(사용자·조직·시스템 설정)
    public GroupedOpenApi systemApi() {
        return group("2-system", "/api/system/**");
    }

    @Bean // 문서 그룹: 권한·메뉴
    public GroupedOpenApi accessApi() {
        return group("3-access", "/api/access/**");
    }

    @Bean // 문서 그룹: 기준정보(공통코드·메시지·파일정책)
    public GroupedOpenApi masterApi() {
        return group("4-master", "/api/master/**");
    }

    @Bean // 문서 그룹: 공통 서비스(파일·알림·결재)
    public GroupedOpenApi platformApi() {
        return group("5-platform", "/api/platform/**");
    }

    @Bean // 문서 그룹: 운영·감사 로그
    public GroupedOpenApi operationApi() {
        return group("6-operation", "/api/operation/**");
    }

    @Bean // 문서 그룹: 지원(데이터 사전)
    public GroupedOpenApi supportApi() {
        return group("7-support", "/api/support/**");
    }

    /**
     * 메소드명 : group
     * 하는 일  : URL 패턴으로 문서 그룹 생성 (Builder 패턴)
     * @param name 그룹명 (화면 선택 목록에 표시, 숫자 접두어로 정렬)
     * @param path 포함할 URL 패턴 (** = 하위 전체)
     * @return 문서 그룹
     */
    private static GroupedOpenApi group(String name, String path) {
        return GroupedOpenApi.builder().group(name).pathsToMatch(path).build();
    }
}

/* ============================================================================
 * [코드 리뷰] Swagger 그룹 설정. 데이터 흐름: 기동 시 Controller 스캔 → URL 접두어로 그룹 분류 → /swagger-ui 에서 확인.
 * - [주의] Swagger 경로는 SecurityConfig 공개 경로에 없어 로그인 후에만 볼 수 있다. 공개가 필요하면 승인 후 dev 에서만 허용한다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) @Configuration + @Bean : 직접 만든 객체를 Spring 이 관리하게 등록하는 방법. 다른 곳에서 주입받아 쓸 수 있다.
 * 2) Builder 패턴 : builder().group(..).pathsToMatch(..).build() 처럼 설정값을 이름 붙여 하나씩 넣고 마지막에 객체를 만든다.
 * ============================================================================
 */
