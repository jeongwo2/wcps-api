package com.ruda.wcp.global.config;

import java.sql.Connection;
import java.sql.SQLException;

import javax.sql.DataSource;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.config.DatabaseConnectionChecker
 * 프로그램 목적: dev·prod 기동 직후 DB 연결을 한 번 확인한다.
 *  - 업무 설명: 연결 풀은 첫 사용 때 연결을 맺기 때문에, 계정·비밀번호·주소가 틀려도 서버는 "Started" 로 뜨고
 *    첫 요청에서야 500 오류가 난다. 기동 시점에 바로 실패시켜 원인(주소·계정·권한)을 한눈에 알려준다.
 *  - 비밀번호는 메시지·로그에 절대 남기지 않는다(주소·계정·오류 코드만 기록).
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 연결 확인(유효성 검사)  2) 실패 시 원인 안내와 함께 기동 중단
 * 코딩 순서 : ① 연결 획득 → ② isValid → ③ 실패 시 IllegalStateException
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Slf4j
@Component
@Profile({ "dev", "prod" }) // local(H2 내장)은 확인이 필요 없다
// 기본은 켜짐. 실제 DB 없이 설정만 검증하는 테스트는 wcp.startup.db-check=false 로 끈다
@ConditionalOnProperty(name = "wcp.startup.db-check", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DatabaseConnectionChecker implements ApplicationRunner {

    private static final int VALID_TIMEOUT_SECONDS = 3;

    private final DataSource dataSource;

    @Override // ApplicationRunner: 모든 Bean 이 준비되고 서버가 뜬 직후 한 번 실행된다
    public void run(ApplicationArguments args) {
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.isValid(VALID_TIMEOUT_SECONDS)) {
                throw new IllegalStateException("DB 연결은 되었으나 응답이 유효하지 않습니다. DB 서버 상태를 확인하세요.");
            }
            // [보안] 드라이버가 돌려주는 URL 에는 ?user=...&password=... 가 붙을 수 있다 → 쿼리 문자열(자격 증명)을 제거하고 주소·DB 명만 기록한다
            log.info("DB connection OK: {}", connection.getMetaData().getURL().replaceFirst("\\?.*$", ""));
        } catch (SQLException e) {
            // [주의] 비밀번호는 출력하지 않는다. 오류 코드(예: 1045 = 인증 실패, 1049 = DB 없음)와 대응 방법만 안내한다
            throw new IllegalStateException("DB 연결에 실패했습니다. (SQLState=" + e.getSQLState() + ", errorCode=" + e.getErrorCode() + ")"
                    + " → 1045: 계정/비밀번호(WCP_DB_USERNAME·WCP_DB_PASSWORD 또는 .env) 확인, 1049: DB(wcps) 생성 여부 확인,"
                    + " 연결 거부/시간 초과: WCP_DB_URL(주소·포트)과 MariaDB 실행 여부 확인", e);
        }
    }
}
