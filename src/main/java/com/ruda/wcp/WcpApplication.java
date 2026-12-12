package com.ruda.wcp;

import java.util.Arrays;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/* ============================================================================
 * 파일명: com.ruda.wcp.WcpApplication
 * 프로그램 목적: 웹 공통 플랫폼(WCPS) 백엔드 API 서버의 시작점(main)으로, 실행 환경(profile)을 정하고 Spring Boot 를 기동한다.
 *  - 업무 설명: profile 은 서버 종류별 설정 묶음이다. local = 개발자 PC(H2 내장 DB), dev = 개발 서버(MariaDB), prod = 운영 서버(MariaDB).
 *               profile 을 깜빡하고 실행해도 개발 DB 를 쓰도록 기본값을 두고, 기동 시점에 생기는 로그 경고·재시작 문제를 미리 막는다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 실행 profile 결정(미지정 시 dev)  2) 기동 시점 안전 설정(사전 로딩·자동 재시작 끄기)  3) Spring Boot 기동
 * 코딩 순서 : ① 상수(profile·속성 이름) → ② main(1단계 사전 설정 → 2단계 profile 결정 → 3단계 기동)
 *             → ③ requestedProfiles(요청 profile 읽기) → ④ isServerProfile(서버 profile 판단)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * 2026.11.15  WCPS    직접 실행 시 profile 미지정이면 dev 로 기동, dev·prod 는 devtools 자동 재시작 OFF
 * ============================================================================
 * [연계] profile 별 설정: application-local.yml / application-dev.yml / application-prod.yml,
 *        로그 설정: logback-spring.xml, 개발 서버 접속 정보: .env.dev (run-dev.cmd 가 읽는다)
 */
@SpringBootApplication // 컴포넌트 스캔(com.ruda.wcp 하위 Bean 자동 등록) + 자동 설정 + 설정 클래스를 한 번에 켠다
@EnableScheduling // 완료된 공개 계정 요청의 개인정보 보관기간 정리를 실행한다
public class WcpApplication {

    /** 실행 profile 을 지정하지 않았을 때 쓰는 기본값: 개발 서버(MariaDB). H2 local 은 profile=local 로 명시해야 한다 */
    private static final String DEFAULT_PROFILE = "dev";

    /** DB 설정을 가진 환경 profile 이름. dev·prod 는 서버 환경이라 devtools 자동 재시작을 끈다 */
    private static final String PROFILE_LOCAL = "local";
    private static final String PROFILE_DEV = "dev";
    private static final String PROFILE_PROD = "prod";

    /** profile 을 지정하는 세 가지 방법의 이름 (실행 인자 / -D 옵션 / 환경변수) */
    private static final String ARG_PROFILES_ACTIVE = "--spring.profiles.active=";
    private static final String PROP_PROFILES_ACTIVE = "spring.profiles.active";
    private static final String ENV_PROFILES_ACTIVE = "SPRING_PROFILES_ACTIVE";

    /** Spring 이 읽는 시스템 속성 이름 */
    private static final String PROP_PREINITIALIZER_IGNORE = "spring.backgroundpreinitializer.ignore";
    private static final String PROP_DEVTOOLS_RESTART = "spring.devtools.restart.enabled";

    /**
     * 메소드명 : main
     * 하는 일  : 기동 전 안전 설정과 실행 profile 을 정한 뒤 Spring Boot 애플리케이션을 시작한다.
     * @param args 실행 인자 (예: --spring.profiles.active=dev --server.port=8081)
     * <pre>
     *  [사용처] IDE 실행(Run), java -cp 직접 실행, mvnw spring-boot:run, run-dev.cmd, 실행 jar
     *  [참고]   테스트(@SpringBootTest)는 main 을 거치지 않으므로 아래 기본 profile 설정이 적용되지 않는다.
     * </pre>
     */
    public static void main(String[] args) {
        // [1 단계] 기동 시점 로그 경고 방지
        // [주의] Spring 이 Hibernate Validator 등을 백그라운드 스레드로 미리 로딩(BackgroundPreinitializer)할 때,
        //        Logback 설정(logback-spring.xml)이 적용되기 전에 jboss-logging 이 로그를 남기면
        //        "No appenders present in context [default] for logger [...]" 경고가 나온다(기동 시점 경쟁).
        //        사전 로딩은 첫 요청 속도를 조금 높이는 최적화일 뿐이라 끈다.
        System.setProperty(PROP_PREINITIALIZER_IGNORE, "true");

        // [2 단계] 실행 profile 결정: 지정이 없으면 개발(dev)로 실행
        // [변경 2026.11.15] profile 을 빼먹고 실행해도 H2 가 아니라 개발 DB(MariaDB)에 붙도록 기본값을 dev 로 한다.
        String profiles = requestedProfiles(args);
        if (profiles == null || profiles.isBlank()) {
            System.setProperty(PROP_PROFILES_ACTIVE, DEFAULT_PROFILE);
            profiles = DEFAULT_PROFILE;
        } else if (!hasDatabaseProfile(profiles)) {
            // [주의] local/dev/prod 가 하나도 없으면(예: personal 만 지정) DB 접속 설정이 없어 Spring 이 기본 임베디드 H2 를 만든다.
            //        그 DB 는 테이블이 없는 빈 DB 라 로그인 등 모든 API 가 "Table TB_USER not found (this database is empty)" 로 실패한다.
            //        DB 설정이 있는 profile(dev)을 함께 켜서 이를 막는다. (개인 설정 profile 은 그대로 유지)
            profiles = profiles + "," + DEFAULT_PROFILE;
            System.setProperty(PROP_PROFILES_ACTIVE, profiles);
        }

        // [주의] dev·prod 서버는 devtools 자동 재시작을 끈다. 빌드가 target/classes 를 다시 쓰는 도중 재시작되면
        //        반쯤 복사된 설정(logback-spring.xml 등)을 읽어 기동이 실패하거나 로그가 사라질 수 있다.
        //        재시작기는 application*.yml 을 읽기 전에 초기화되므로 yml 이 아니라 시스템 속성으로 지정해야 한다.
        if (isServerProfile(profiles)) {
            System.setProperty(PROP_DEVTOOLS_RESTART, "false");
        }

        // [3 단계] Spring Boot 기동 (Tomcat 시작, Bean 등록, 설정 파일 로딩)
        SpringApplication.run(WcpApplication.class, args);
    }

    /**
     * 메소드명 : requestedProfiles
     * 하는 일  : 사용자가 지정한 실행 profile 문자열을 찾는다. 같은 값이 여러 곳에 있으면 실행 인자가 가장 우선한다.
     * @param args main 에 전달된 실행 인자
     * @return 쉼표로 이어진 profile 문자열 (예: "dev", "local,personal"), 지정이 없으면 null
     * <pre>
     *  [우선순위] 실행 인자(--spring.profiles.active) → -Dspring.profiles.active → 환경변수 SPRING_PROFILES_ACTIVE
     *  [사용처] WcpApplication.main
     * </pre>
     */
    private static String requestedProfiles(String[] args) {
        // 낮은 우선순위(환경변수)부터 읽고, 높은 우선순위(실행 인자)로 덮어쓴다
        String profiles = System.getProperty(PROP_PROFILES_ACTIVE, System.getenv(ENV_PROFILES_ACTIVE));
        for (String arg : args) {
            if (arg.startsWith(ARG_PROFILES_ACTIVE)) {
                profiles = arg.substring(ARG_PROFILES_ACTIVE.length());
            }
        }
        return profiles;
    }

    /**
     * 메소드명 : isServerProfile
     * 하는 일  : 서버 환경(dev 또는 prod) profile 이 하나라도 포함되어 있는지 판단한다.
     * @param profiles 쉼표로 이어진 profile 문자열 (예: "dev", "local,personal")
     * @return dev 또는 prod 가 포함되면 true
     * <pre>
     *  [사용처] WcpApplication.main (서버 profile 이면 devtools 자동 재시작을 끈다)
     * </pre>
     */
    /**
     * 메소드명 : hasDatabaseProfile
     * 하는 일  : DB 접속 설정을 가진 profile(local, dev, prod)이 하나라도 포함되어 있는지 판단한다.
     * @param profiles 쉼표로 이어진 profile 문자열 (예: "personal", "local,personal")
     * @return local, dev, prod 중 하나라도 있으면 true
     * <pre>
     *  [사용처] WcpApplication.main (없으면 dev 를 함께 켠다)
     * </pre>
     */
    private static boolean hasDatabaseProfile(String profiles) {
        return Arrays.stream(profiles.split(","))
                .map(String::trim)
                .anyMatch(profile -> PROFILE_LOCAL.equals(profile) || PROFILE_DEV.equals(profile) || PROFILE_PROD.equals(profile));
    }

    private static boolean isServerProfile(String profiles) {
        return Arrays.stream(profiles.split(","))
                .map(String::trim)
                .anyMatch(profile -> PROFILE_DEV.equals(profile) || PROFILE_PROD.equals(profile));
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 실행 profile 결정(미지정 시 dev) → 기동 시점 안전 설정 → SpringApplication.run.
 * - 데이터 흐름 : 실행 인자/-D/환경변수 → requestedProfiles → (없으면 dev) → 시스템 속성 설정 → Spring Boot 가 application-{profile}.yml 로딩.
 * - 개선 포인트 :
 *   1) 시스템 속성 대신 SpringApplication.setAdditionalProfiles / setDefaultProperties 로도 가능하지만,
 *      devtools 재시작기와 로깅 사전 로딩은 SpringApplication 생성 전에 결정되므로 지금처럼 속성으로 둔다.
 *   2) TODO:[개선안] 서버 profile 이 늘어나면(stg 등) PROFILE_* 상수를 목록(Set)으로 바꿔 관리한다.
 *   3) profile 오타(예: "dve")도 DB profile 이 없는 경우로 보아 dev 를 함께 켠다(빈 기본 H2 방지). 허용 목록 검사를 추가하면 더 명확하다.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) profile : 같은 소스를 환경(개발 PC/개발 서버/운영)마다 다른 설정으로 실행하는 장치다. application-dev.yml 은 dev 일 때만 읽힌다.
 * 2) 시스템 속성(System.setProperty) : JVM 안에서 공유되는 설정 값이다. Spring 은 기동 초기에 이 값을 읽으므로 run 호출 전에 설정해야 한다.
 * ============================================================================
 */
