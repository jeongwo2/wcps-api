package com.ruda.wcp.global.config;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import javax.sql.DataSource;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.global.config.SchemaConsistencyChecker
 * 프로그램 목적: dev·prod 기동 직후 "서버 코드가 쓰는 테이블·컬럼"이 DB 에 있는지 확인해, 빠진 것을 한 번에 로그로 알려준다.
 *  - 업무 설명: DDL(CHANGEDDL)이 서버 배포보다 늦게 반영되면 화면을 누를 때마다 'Unknown column'·'Table doesn't exist' 가
 *    하나씩 터진다. 기동 시점에 누락 목록과 적용할 DDL 섹션을 한 줄로 모아 보여준다.
 *  - 기동을 막지 않는다(경고 로그만). 점검 자체가 실패해도 서버는 그대로 뜬다.
 * -----------------------------------------------------------------------
 * 주요 기능 : 1) 필수 테이블·컬럼 존재 확인(DatabaseMetaData)  2) 누락 항목을 DDL 섹션별로 묶어 ERROR 로그 1건 출력
 * 코딩 순서 : ① 필수 구조 목록(REQUIRED) → ② 테이블별 컬럼 조회 → ③ 누락 계산 → ④ 로그
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.22  WCPS    최초작성 (DDL 미반영 오류를 기동 시 한 번에 안내)
 * ============================================================================
 * [유지보수] 새 DDL 섹션이 CHANGEDDL 에 추가되면 REQUIRED 에 그 섹션의 테이블·컬럼을 같이 추가한다.
 */
@Slf4j
@Component
@Profile({ "dev", "prod" }) // local(H2)은 최신 스키마를 새로 만들어 쓰므로 점검이 필요 없다
@ConditionalOnProperty(name = "wcp.startup.db-check", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class SchemaConsistencyChecker implements ApplicationRunner {

    /** 필수 구조 1건: 테이블, 컬럼(null 이면 테이블 존재만 확인), 이 구조를 만드는 CHANGEDDL 섹션 번호. */
    private record Required(String table, String column, int ddlSection) {
    }

    /** 2026-11 CHANGEDDL 섹션 27~39 이 만드는 구조. 새 섹션이 늘면 여기에 추가한다. */
    private static final List<Required> REQUIRED = List.of(
            new Required("tb_auth_request", null, 27),
            new Required("tb_sys_log", "log_seq", 39),
            new Required("tb_sys_log", "log_cat_cd", 39),
            new Required("tb_sys_log", "parent_log_seq", 39),
            new Required("tb_if_system", null, 29),
            new Required("tb_if_run", null, 29),
            new Required("tb_if_record", null, 29),
            new Required("tb_if_request", null, 29),
            new Required("tb_if_command", null, 29),
            new Required("tb_dept", "dept_nm_en", 30),
            new Required("tb_dept", "dept_type_code", 30),
            new Required("tb_dept", "source_code", 30),
            new Required("tb_dept", "portal_visible_yn", 30),
            new Required("tb_dept", "approval_auto_yn", 30),
            new Required("tb_dept", "valid_from", 30),
            new Required("tb_dept", "valid_to", 30),
            new Required("tb_user", "external_no", 31),
            new Required("tb_user", "user_nm_en", 31),
            new Required("tb_user", "extension_tel", 31),
            new Required("tb_user", "admin_memo", 31),
            new Required("tb_user", "valid_from", 31),
            new Required("tb_user", "valid_to", 31),
            new Required("tb_user", "auth_version", 31),
            new Required("tb_author_grp", "role_type_code", 32),
            new Required("tb_author_grp", "prio_ord", 32),
            new Required("tb_author_grp", "act_read_yn", 32),
            new Required("tb_author_grp", "act_create_yn", 32),
            new Required("tb_author_grp", "act_update_yn", 32),
            new Required("tb_author_grp", "act_delete_yn", 32),
            new Required("tb_author_grp", "act_appr_yn", 32),
            new Required("tb_author_grp", "act_excel_yn", 32),
            new Required("tb_author_grp", "act_unmask_yn", 32),
            new Required("tb_author_grp", "sys_dflt_yn", 32),
            new Required("tb_menu", "portal_type_code", 33),
            new Required("tb_menu", "supp_read_yn", 33),
            new Required("tb_menu", "supp_excel_yn", 33),
            new Required("tb_cmmn_code_grp", "sys_type_code", 33),
            new Required("tb_cmmn_code", "valid_from", 33),
            new Required("tb_cmmn_code", "valid_to", 33),
            new Required("tb_sys_config", "conf_cat_code", 33),
            new Required("tb_ntcn_tmpl", "urgent_yn", 33),
            new Required("tb_board", "board_type_code", 33),
            new Required("tb_board", "read_role_code", 33),
            new Required("tb_board", "write_role_code", 33),
            new Required("tb_file", "scan_status_code", 33),
            new Required("tb_aprv_form", null, 34),
            new Required("tb_aprv_doc", "form_id", 34),
            new Required("tb_attendance", "in_ip", 34),
            new Required("tb_attendance", "out_ip", 34),
            new Required("tb_doc_document", "scope_code", 34),
            new Required("tb_doc_document", "dept_id", 34),
            new Required("tb_doc_document", "file_grp_id", 34),
            new Required("tb_meet_room", null, 34),
            new Required("tb_meet_rsv", null, 34),
            new Required("tb_survey_event_rsp", null, 34),
            new Required("tb_user_ntcn_setting", "web_yn", 34),
            new Required("tb_user_ntcn_setting", "mail_yn", 34),
            new Required("tb_user_ntcn_setting", "sms_yn", 34),
            new Required("tb_std_domain", "dom_grp_code", 35),
            new Required("tb_dev_task", "menu_id", 35),
            new Required("tb_dev_milestone", "start_date", 35),
            new Required("tb_dev_build", "env_code", 35),
            new Required("tb_dev_build", "commit_sha", 35),
            new Required("tb_dev_doc_table", null, 36),
            new Required("tb_aprv_form", "default_line_json", 38),
            new Required("tb_aprv_doc", "doc_no", 38),
            new Required("tb_aprv_doc", "draft_dt", 38),
            new Required("tb_aprv_doc", "comp_dt", 38),
            new Required("tb_aprv_line", "act_user_id", 38),
            new Required("tb_aprv_line", "appr_type_code", 38));

    private final DataSource dataSource;

    /**
     * 메소드명 : run
     * 하는 일  : 기동 직후 필수 구조를 점검하고 결과를 로그로 남긴다. 점검 실패는 경고만 남기고 기동은 계속한다.
     * @param args 기동 인자(사용하지 않음)
     */
    @Override // ApplicationRunner: 서버가 뜬 직후 한 번 실행된다
    public void run(ApplicationArguments args) {
        try (Connection connection = dataSource.getConnection()) {
            Map<Integer, List<String>> missingBySection = findMissing(connection);
            if (missingBySection.isEmpty()) {
                log.info("[DB 스키마 점검] 필수 테이블·컬럼 {}건 확인 완료", REQUIRED.size());
                return;
            }
            // 섹션별로 묶어 한 줄로 출력 (예: 섹션 29=[tb_if_run, tb_if_system] / 섹션 30=[tb_dept.dept_nm_en])
            log.error("[DB 스키마 점검] DB 에 반영되지 않은 구조가 있습니다. database/seed 의 P20261121_apply_sections_27_31_mariadb.sql 등 "
                    + "미적용 DDL 을 먼저 적용하세요. 누락(CHANGEDDL 섹션=항목)={}", missingBySection);
        } catch (SQLException | RuntimeException e) {
            // 점검 실패가 기동을 막으면 안 된다. 원인만 남기고 계속한다(스택은 남기지 않음: 연결 오류는 DatabaseConnectionChecker 가 별도 안내)
            log.warn("[DB 스키마 점검] 점검을 수행하지 못했습니다: {}", e.getClass().getSimpleName());
        }
    }

    /** 필수 구조 중 DB 에 없는 것을 DDL 섹션별로 모은다. 테이블 단위로 컬럼을 한 번만 조회한다. */
    private Map<Integer, List<String>> findMissing(Connection connection) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        Map<String, Set<String>> columnsByTable = new LinkedHashMap<>();
        for (Required required : REQUIRED) {
            columnsByTable.computeIfAbsent(required.table(), table -> loadColumns(metaData, connection, table));
        }
        Map<Integer, List<String>> missing = new LinkedHashMap<>();
        for (Required required : REQUIRED) {
            Set<String> columns = columnsByTable.get(required.table());
            boolean tableMissing = columns.isEmpty();
            boolean columnMissing = required.column() != null && !columns.contains(required.column());
            if (tableMissing && required.column() == null) {
                add(missing, required.ddlSection(), required.table());
            } else if (columnMissing && !tableMissing) {
                add(missing, required.ddlSection(), required.table() + "." + required.column());
            }
        }
        return missing;
    }

    /** 테이블의 컬럼명(소문자) 집합. 테이블이 없으면 빈 집합. */
    private Set<String> loadColumns(DatabaseMetaData metaData, Connection connection, String table) {
        Set<String> columns = new HashSet<>();
        try (ResultSet rs = metaData.getColumns(connection.getCatalog(), null, table, "%")) {
            while (rs.next()) {
                // 다른 테이블이 패턴(_ 는 한 글자 와일드카드)에 우연히 걸리지 않도록 이름을 한 번 더 비교한다
                if (table.equalsIgnoreCase(rs.getString("TABLE_NAME"))) {
                    columns.add(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return columns;
    }

    private static void add(Map<Integer, List<String>> map, int section, String item) {
        map.computeIfAbsent(section, key -> new ArrayList<>()).add(item);
    }
}

/* ============================================================================
 * [코드 리뷰]
 * - 주요 기능 : 기동 시 DB 구조(테이블·컬럼) 누락을 DDL 섹션별로 한 번에 안내. 기동은 막지 않는다.
 * - 데이터 흐름 : ApplicationRunner → DatabaseMetaData.getColumns(테이블별 1회) → 누락 계산 → ERROR 로그 1건.
 * - 개선 포인트 : 필수 목록(REQUIRED)을 수동 유지한다. 장기적으로는 Flyway 같은 마이그레이션 도구로 대체하는 것이 안전하다(의존성 추가 = 승인 필요).
 *
 * [초보 개발자 핵심 개념 2가지]
 * 1) DatabaseMetaData : JDBC 가 DB 의 테이블·컬럼 정보를 조회해 주는 표준 API. DB 종류가 달라도 같은 방식으로 쓴다.
 * 2) ApplicationRunner : 스프링 부트가 완전히 기동한 직후 한 번 실행하는 훅. 기동 시점 점검에 쓴다.
 * ============================================================================
 */
