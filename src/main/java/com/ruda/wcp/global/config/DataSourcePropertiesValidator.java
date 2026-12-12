package com.ruda.wcp.global.config;

import java.util.List;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.config.DataSourcePropertiesValidator
 * 프로그램 목적: dev/prod 기동 시 DB 접속 정보(환경변수)가 빠졌는지 검사해, 누락이면 서버 기동을 즉시 중단한다.
 *  - 업무 설명: Spring 은 해석되지 않은 ${WCP_DB_URL} 을 문자열 그대로 두고, DB 커넥션 풀(Hikari)은 처음 쓸 때 접속한다.
 *               검증이 없으면 설정 누락 상태로 서버가 정상 기동된 것처럼 보이다가 첫 요청에서 장애가 난다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 필수 속성 목록 정의  2) 누락·미해석 값 검사  3) 기동 중단 + 속성명 안내
 * 코딩 순서 : ① 필수 속성 상수 → ② InitializingBean 구현 → ③ 누락 판단(isMissing)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.11  WCPS    최초작성
 * ============================================================================
 * [보안] 오류 메시지에는 값이 아니라 속성명만 넣는다 (비밀번호·접속 주소 노출 방지).
 */
@Component // Spring Bean 등록 → 기동 시 자동 실행
@Profile({"dev", "prod"}) // dev·prod 에서만 동작 (local 은 H2 내장 DB 라 검사 불필요)
public class DataSourcePropertiesValidator implements InitializingBean {

    static final List<String> REQUIRED_PROPERTIES = List.of(
            "spring.datasource.url",
            "spring.datasource.username",
            "spring.datasource.password");

    private static final String UNRESOLVED_PLACEHOLDER_PREFIX = "${";

    private final Environment environment;

    /** 생성자 주입: Environment = yml·환경변수·시스템 프로퍼티를 합친 설정 조회 객체 */
    public DataSourcePropertiesValidator(Environment environment) {
        this.environment = environment;
    }

    /**
     * 메소드명 : afterPropertiesSet
     * 하는 일  : Bean 생성 직후 필수 DB 속성 누락 검사
     * @throws IllegalStateException 누락된 속성이 있을 때 (기동 중단)
     */
    @Override // InitializingBean: Bean 준비가 끝나면 Spring 이 자동 호출
    public void afterPropertiesSet() {
        // Stream filter: 필수 속성 중 "누락된 것"만 골라 목록으로 만든다
        List<String> missing = REQUIRED_PROPERTIES.stream()
                .filter(this::isMissing)
                .toList();
        if (missing.isEmpty()) {
            return;
        }
        throw new IllegalStateException(
                "DB 접속 정보가 설정되지 않았습니다: " + missing
                        + " → 환경변수 WCP_DB_URL / WCP_DB_USERNAME / WCP_DB_PASSWORD 를 설정하거나,"
                        + " 실행 폴더에 .env.dev 파일(양식: .env.dev)을 만들어 주세요. (비밀번호는 기본값이 없습니다)");
    }

    private boolean isMissing(String key) {
        String value;
        try {
            value = environment.getProperty(key);
        } catch (IllegalArgumentException unresolvedPlaceholder) {
            // ${WCP_DB_URL} 등 환경변수 미설정 시 발생 → 누락으로 판단
            return true;
        }
        return !StringUtils.hasText(value) || value.startsWith(UNRESOLVED_PLACEHOLDER_PREFIX);
    }
}

/* ============================================================================
 * [코드 리뷰] 기동 시 설정 검증(Fail-fast). 데이터 흐름: 기동 → Bean 생성 → afterPropertiesSet → 누락 시 예외 → 기동 실패 로그.
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) Fail-fast : 문제가 있으면 운영 중이 아니라 기동 시점에 바로 실패시킨다. 장애를 일찍, 원인이 분명할 때 발견한다.
 * 2) @Profile : 실행 환경(local/dev/prod)에 따라 Bean 등록 여부를 바꾼다. 같은 코드로 환경별 동작을 다르게 할 수 있다.
 * ============================================================================
 */
