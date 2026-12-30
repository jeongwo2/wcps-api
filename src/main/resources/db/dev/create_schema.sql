-- =====================================================================
-- 파일명      : wcps-api/src/main/resources/db/dev/create_schema.sql
-- 프로그램 목적: dev(MariaDB 10.11) 최종 스키마 전체 DDL
-- 내용       : V001__create_tables.sql + CHANGEDDL(UNIQUE KEY, updated_at DATETIME(3), 컬럼 추가) 의 최종 구조. 테이블 82개.
-- 재실행      : CREATE TABLE IF NOT EXISTS 라 이미 있는 테이블은 건드리지 않는다(구조 변경은 CHANGEDDL/CHANGESQL 로).
--               완전히 새로 만들 때만 아래 [선택] DROP 구간의 주석을 풀어 실행한다. DDL 은 즉시 커밋되므로 실행 전 백업.
-- 순서        : FK 검사를 끄고 테이블(PK·UNIQUE·CHECK·FK·인덱스 포함)을 만든 뒤 다시 켠다. 운영 DB 실행 금지.
-- 생성 도구   : database/tools/build_db_scripts.py (직접 고치지 말고 원본을 고친 뒤 재생성)
-- =====================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- [선택] 전체 초기화 (주의: 데이터가 모두 삭제된다)
-- DROP TABLE IF EXISTS tb_dev_doc_table;
-- DROP TABLE IF EXISTS tb_survey_event_rsp;
-- DROP TABLE IF EXISTS tb_meet_rsv;
-- DROP TABLE IF EXISTS tb_meet_room;
-- DROP TABLE IF EXISTS tb_aprv_form;
-- DROP TABLE IF EXISTS tb_if_command;
-- DROP TABLE IF EXISTS tb_if_request;
-- DROP TABLE IF EXISTS tb_if_record;
-- DROP TABLE IF EXISTS tb_if_run;
-- DROP TABLE IF EXISTS tb_if_system;
-- DROP TABLE IF EXISTS tb_auth_request;
-- DROP TABLE IF EXISTS tb_inquiry;
-- DROP TABLE IF EXISTS tb_user_ntcn_setting;
-- DROP TABLE IF EXISTS tb_user_favorite;
-- DROP TABLE IF EXISTS tb_svc_request;
-- DROP TABLE IF EXISTS tb_batch_run;
-- DROP TABLE IF EXISTS tb_banner;
-- DROP TABLE IF EXISTS tb_faq;
-- DROP TABLE IF EXISTS tb_dept_manager;
-- DROP TABLE IF EXISTS tb_user_concurrent_post;
-- DROP TABLE IF EXISTS tb_dev_build;
-- DROP TABLE IF EXISTS tb_dev_milestone;
-- DROP TABLE IF EXISTS tb_dev_task;
-- DROP TABLE IF EXISTS tb_dev_doc;
-- DROP TABLE IF EXISTS tb_std_request;
-- DROP TABLE IF EXISTS tb_std_term_word;
-- DROP TABLE IF EXISTS tb_std_term;
-- DROP TABLE IF EXISTS tb_std_word;
-- DROP TABLE IF EXISTS tb_std_domain;
-- DROP TABLE IF EXISTS tb_leave_request;
-- DROP TABLE IF EXISTS tb_leave_balance;
-- DROP TABLE IF EXISTS tb_attendance;
-- DROP TABLE IF EXISTS tb_doc_share;
-- DROP TABLE IF EXISTS tb_doc_document;
-- DROP TABLE IF EXISTS tb_user_leave;
-- DROP TABLE IF EXISTS tb_aprv_line;
-- DROP TABLE IF EXISTS tb_aprv_doc;
-- DROP TABLE IF EXISTS tb_notice;
-- DROP TABLE IF EXISTS tb_ops_check;
-- DROP TABLE IF EXISTS tb_master_change_his;
-- DROP TABLE IF EXISTS tb_user_transfer;
-- DROP TABLE IF EXISTS tb_batch_job;
-- DROP TABLE IF EXISTS tb_category;
-- DROP TABLE IF EXISTS tb_biz_calendar;
-- DROP TABLE IF EXISTS tb_personal_schedule;
-- DROP TABLE IF EXISTS tb_board_author;
-- DROP TABLE IF EXISTS tb_notice_read;
-- DROP TABLE IF EXISTS tb_notice_target;
-- DROP TABLE IF EXISTS tb_board_comment;
-- DROP TABLE IF EXISTS tb_board_post;
-- DROP TABLE IF EXISTS tb_board;
-- DROP TABLE IF EXISTS tb_file_policy_ext;
-- DROP TABLE IF EXISTS tb_user_group_auth;
-- DROP TABLE IF EXISTS tb_user_group_member;
-- DROP TABLE IF EXISTS tb_user_group;
-- DROP TABLE IF EXISTS tb_user_author_his;
-- DROP TABLE IF EXISTS tb_sys_log;
-- DROP TABLE IF EXISTS tb_ntcn_his;
-- DROP TABLE IF EXISTS tb_ntcn_tmpl;
-- DROP TABLE IF EXISTS tb_file;
-- DROP TABLE IF EXISTS tb_file_grp;
-- DROP TABLE IF EXISTS tb_file_policy;
-- DROP TABLE IF EXISTS tb_cmmn_msg;
-- DROP TABLE IF EXISTS tb_uom_position_standard_his;
-- DROP TABLE IF EXISTS tb_uom_position_standard_sys;
-- DROP TABLE IF EXISTS tb_uom_position_standard;
-- DROP TABLE IF EXISTS tb_cmmn_code;
-- DROP TABLE IF EXISTS tb_cmmn_code_grp;
-- DROP TABLE IF EXISTS tb_menu_prog;
-- DROP TABLE IF EXISTS tb_author_prog;
-- DROP TABLE IF EXISTS tb_author_menu;
-- DROP TABLE IF EXISTS tb_prog_api_map;
-- DROP TABLE IF EXISTS tb_prog;
-- DROP TABLE IF EXISTS tb_menu;
-- DROP TABLE IF EXISTS tb_user_author;
-- DROP TABLE IF EXISTS tb_author_grp;
-- DROP TABLE IF EXISTS tb_sec_policy;
-- DROP TABLE IF EXISTS tb_sys_config;
-- DROP TABLE IF EXISTS tb_employee;
-- DROP TABLE IF EXISTS tb_user;
-- DROP TABLE IF EXISTS tb_dept;
-- DROP TABLE IF EXISTS tb_sys;

-- ---------------------------------------------------------------------
-- 테이블 생성
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tb_sys (
    sys_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '관리 대상 업무 시스템 고유 식별자(PK)',
    sys_code VARCHAR(20) NOT NULL COMMENT '업무 시스템 코드(중복 불가)',
    sys_nm VARCHAR(100) NOT NULL COMMENT '관리 대상 업무 시스템명',
    sys_desc VARCHAR(500) NULL COMMENT '시스템의 목적 및 주요 기능 설명',
    domain_url VARCHAR(255) NULL COMMENT '업무 시스템의 대표 접속 URL',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '시스템 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '시스템 정보 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    CONSTRAINT pk_tb_sys PRIMARY KEY (sys_id),
    CONSTRAINT uk_tb_sys_code UNIQUE (sys_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='시스템 정보';

CREATE TABLE IF NOT EXISTS tb_dept (
    dept_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '조직·부서 고유 식별자(PK)',
    parent_id BIGINT UNSIGNED NULL COMMENT '상위 부서 식별자(tb_dept.dept_id 참조, 최상위 부서는 NULL)',
    dept_code VARCHAR(10) NOT NULL COMMENT '부서 업무 코드(D + 숫자 9자리, 중복 불가)',
    dept_nm VARCHAR(100) NOT NULL COMMENT '조직도 및 화면에 표시하는 부서명',
    dept_nm_en VARCHAR(100) NULL COMMENT 'Department English name',
    dept_type_code VARCHAR(20) NOT NULL DEFAULT 'TEAM' COMMENT 'HQ/DIVISION/TEAM/PART/TF',
    source_code VARCHAR(10) NOT NULL DEFAULT 'LOCAL' COMMENT 'HR or LOCAL; server integration only',
    portal_visible_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT 'Portal directory visibility',
    approval_auto_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT 'Default department head approval mapping',
    valid_from DATE NOT NULL DEFAULT '1900-01-01' COMMENT 'Validity start',
    valid_to DATE NOT NULL DEFAULT '9999-12-31' COMMENT 'Validity end',
    dept_desc VARCHAR(500) NULL COMMENT '부서의 역할 및 담당 업무 설명',
    dept_path VARCHAR(500) NULL COMMENT '최상위 부서부터 현재 부서까지의 계층 경로',
    dept_level INT NOT NULL DEFAULT 1 COMMENT '조직 계층 깊이(최상위 부서는 1)',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '동일 상위 부서 내 표시 순서(오름차순)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '부서 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '부서 정보 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    CONSTRAINT pk_tb_dept PRIMARY KEY (dept_id),
    CONSTRAINT uk_tb_dept_code UNIQUE (dept_code),
    KEY ix_tb_dept_parent_sort (parent_id, sort_ordr),
    CONSTRAINT ck_dept_source CHECK (source_code IN ('HR','LOCAL')),
    CONSTRAINT ck_dept_type CHECK (dept_type_code IN ('HQ','DIVISION','TEAM','PART','TF')),
    CONSTRAINT ck_dept_portal CHECK (portal_visible_yn IN ('Y','N')),
    CONSTRAINT ck_dept_auto CHECK (approval_auto_yn IN ('Y','N')),
    CONSTRAINT ck_dept_period CHECK (valid_from <= valid_to),
    CONSTRAINT fk_tb_dept_parent FOREIGN KEY (parent_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='조직·부서 정보';

CREATE TABLE IF NOT EXISTS tb_user (
    user_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '사용자 고유 식별자(PK, 로그인 ID와 구분)',
    external_no VARCHAR(30) NULL COMMENT 'External account management number',
    user_nm_en VARCHAR(100) NULL COMMENT 'English name for non-staff accounts',
    extension_tel VARCHAR(30) NULL COMMENT 'Extension telephone',
    admin_memo VARCHAR(500) NULL COMMENT 'Administrator memo; never diagnostic logged',
    valid_from DATE NOT NULL DEFAULT '1900-01-01' COMMENT 'Account validity start',
    valid_to DATE NOT NULL DEFAULT '9999-12-31' COMMENT 'Account validity end; finite for new external users',
    auth_version BIGINT NOT NULL DEFAULT 0 COMMENT 'Session revocation epoch',
    login_id VARCHAR(50) NOT NULL COMMENT '로그인에 사용하는 계정 ID(중복 불가)',
    employee_id BIGINT UNSIGNED NULL COMMENT '연결된 직원 식별자(tb_employee.employee_id 참조, 직원이 아닌 외주·계약 사용자는 NULL)',
    user_nm VARCHAR(50) NULL COMMENT '사용자 성명(직원 아닌 사용자만 입력, 직원 연결 시 NULL이며 tb_employee.employee_nm 을 쓴다)',
    password_hash VARCHAR(255) NULL COMMENT '단방향 비밀번호 해시값(SSO 계정은 NULL 허용)',
    auth_type_code VARCHAR(20) NOT NULL DEFAULT 'LOCAL' COMMENT '인증 유형 코드(LOCAL, SSO 등)',
    dept_id BIGINT UNSIGNED NULL COMMENT '사용자의 현재 소속 부서 식별자(tb_dept.dept_id 참조)',
    position_code VARCHAR(20) NULL COMMENT '사용자 직급 코드(직급 공통코드 기준)',
    duty_code VARCHAR(20) NULL COMMENT '사용자 직책 코드(직책 공통코드 기준)',
    email VARCHAR(100) NULL COMMENT '사용자 이메일 주소',
    mobile_no VARCHAR(20) NULL COMMENT '사용자 휴대전화번호',
    status_code VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '계정 상태 코드(ACTIVE, LOCKED, DORMANT 등)',
    password_err_cnt INT NOT NULL DEFAULT 0 COMMENT '비밀번호 검증 실패 누적 횟수',
    lock_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '계정 잠금 여부(Y: 잠금, N: 잠금 해제)',
    locked_at DATETIME(3) NULL COMMENT '계정 잠금 일시(밀리초)',
    last_login_at DATETIME(3) NULL COMMENT '최종 로그인 성공 일시(밀리초)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용자 계정 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '사용자 정보 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    password_hist_json TEXT NULL COMMENT '최근 비밀번호 해시 이력 JSON(재사용 금지 검증용, 평문 저장 금지)',
    password_chg_at DATETIME(3) NULL COMMENT '비밀번호 최종 변경 일시',
    work_desc VARCHAR(500) NULL COMMENT '담당 업무 설명(임직원 찾기 검색 대상)',
    photo_file_id BIGINT UNSIGNED NULL COMMENT '프로필 사진 파일 ID(tb_file)',
    pref_json TEXT NULL COMMENT '개인 설정 JSON(즐겨찾기 순서·대결 설정 등)',
    CONSTRAINT pk_tb_user PRIMARY KEY (user_id),
    CONSTRAINT uk_user_external_no UNIQUE (external_no),
    CONSTRAINT uk_tb_user_employee UNIQUE (employee_id),
    CONSTRAINT uk_tb_user_login_id UNIQUE (login_id),
    KEY ix_tb_user_dept_status (dept_id, status_code, use_yn),
    KEY ix_tb_user_email (email),
    CONSTRAINT ck_user_period CHECK (valid_from <= valid_to),
    CONSTRAINT chk_tb_user_profile CHECK ((employee_id IS NULL AND user_nm IS NOT NULL) OR (employee_id IS NOT NULL AND user_nm IS NULL AND dept_id IS NULL AND position_code IS NULL AND duty_code IS NULL AND email IS NULL AND mobile_no IS NULL)),
    CONSTRAINT fk_tb_user_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_user_employee FOREIGN KEY (employee_id) REFERENCES tb_employee (employee_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_user_photo FOREIGN KEY (photo_file_id) REFERENCES tb_file (file_id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='사용자 정보';

CREATE TABLE IF NOT EXISTS tb_employee (
    employee_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '사원 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '사원이 소속된 시스템 식별자(tb_sys.sys_id 참조)',
    employee_no VARCHAR(30) NOT NULL COMMENT '시스템 내 중복 불가 사번',
    employee_card_no VARCHAR(50) NULL COMMENT '인사카드번호(목록 응답에서는 제외)',
    employee_nm VARCHAR(50) NOT NULL COMMENT '사원 성명',
    dept_id BIGINT UNSIGNED NOT NULL COMMENT '현재 소속 부서 식별자(tb_dept.dept_id 참조)',
    position_code VARCHAR(20) NULL COMMENT '직급 또는 직군',
    duty_code VARCHAR(20) NULL COMMENT '직책 또는 직무',
    status_code VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '재직 상태(ACTIVE, ON_LEAVE, RETIRED)',
    email VARCHAR(100) NULL COMMENT '업무 이메일 주소',
    mobile_no VARCHAR(20) NULL COMMENT '사원 연락처',
    extension_no VARCHAR(10) NULL COMMENT '업무 내선번호',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(Y: 사용, N: 삭제 처리)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '사원 정보 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    CONSTRAINT pk_tb_employee PRIMARY KEY (employee_id),
    CONSTRAINT uk_tb_employee_sys_no UNIQUE (sys_id, employee_no),
    CONSTRAINT uk_tb_employee_sys_card UNIQUE (sys_id, employee_card_no),
    KEY ix_tb_employee_dept_status (sys_id, dept_id, status_code, use_yn),
    CONSTRAINT chk_tb_employee_status CHECK (status_code IN ('ACTIVE', 'ON_LEAVE', 'RETIRED')),
    CONSTRAINT chk_tb_employee_use_yn CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT fk_tb_employee_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_employee_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='WCPS 사원 인사정보';

CREATE TABLE IF NOT EXISTS tb_sys_config (
    config_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '시스템 설정 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '설정을 적용할 시스템 식별자(tb_sys.sys_id 참조)',
    config_key VARCHAR(50) NOT NULL COMMENT '시스템 내 설정 항목을 식별하는 키(시스템별 중복 불가)',
    config_val VARCHAR(500) NOT NULL COMMENT '설정 키에 대응하는 값',
    value_type_code VARCHAR(20) NOT NULL DEFAULT 'STRING' COMMENT '설정 값 자료형 코드(STRING, NUMBER, BOOLEAN, JSON)',
    secret_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '민감정보 마스킹 여부(Y: 마스킹, N: 일반)',
    config_desc VARCHAR(255) NULL COMMENT '설정 목적, 허용값 및 적용 조건 설명',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '설정 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '설정 정보 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    conf_cat_code VARCHAR(20) NOT NULL DEFAULT 'ETC' COMMENT '설정 분류(SEC 보안, CAL 캘린더, ETC 기타 등)',
    CONSTRAINT pk_tb_sys_config PRIMARY KEY (config_id),
    CONSTRAINT uk_tb_sys_config_key UNIQUE (sys_id, config_key),
    KEY ix_tb_sys_config_sys_use (sys_id, use_yn),
    CONSTRAINT fk_tb_sys_config_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='시스템 운영 설정';

CREATE TABLE IF NOT EXISTS tb_sec_policy (
    policy_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '로그인·보안 정책 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '보안 정책 적용 시스템 식별자(tb_sys.sys_id 참조)',
    password_change_cycle INT NOT NULL DEFAULT 90 COMMENT '비밀번호 변경 주기(단위: 일)',
    max_err_cnt INT NOT NULL DEFAULT 5 COMMENT '계정 잠금 판단 비밀번호 검증 실패 허용 횟수',
    session_timeout_min INT NOT NULL DEFAULT 30 COMMENT '사용자 세션의 유휴 만료 시간(단위: 분)',
    password_min_length INT NOT NULL DEFAULT 8 COMMENT '비밀번호 최소 길이(8자 이상)',
    password_complexity_code VARCHAR(20) NOT NULL DEFAULT 'MIXED' COMMENT '비밀번호 복잡도 정책 코드(BASIC, MIXED, STRICT)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '보안 정책 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '보안 정책 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    password_history_cnt INT NOT NULL DEFAULT 3 COMMENT '비밀번호 재사용 금지 횟수(최근 N회)',
    password_rule_json TEXT NULL COMMENT '비밀번호 규칙 JSON(영문·숫자·특수문자 필수 여부)',
    CONSTRAINT pk_tb_sec_policy PRIMARY KEY (policy_id),
    CONSTRAINT ck_sec_policy_hist CHECK (password_history_cnt >= 0),
    CONSTRAINT fk_tb_sec_policy_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='로그인 및 보안 정책';

CREATE TABLE IF NOT EXISTS tb_author_grp (
    author_grp_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '권한그룹 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '권한그룹 소속 시스템 식별자(tb_sys.sys_id 참조)',
    author_grp_code VARCHAR(20) NOT NULL COMMENT '권한그룹 업무 코드(시스템 내 중복 불가)',
    author_grp_nm VARCHAR(100) NOT NULL COMMENT '권한그룹명',
    author_desc VARCHAR(500) NULL COMMENT '권한그룹의 목적, 부여 대상 및 운영 기준 설명',
    data_scope_code VARCHAR(20) NOT NULL DEFAULT 'ALL' COMMENT '데이터 접근범위 코드(ALL: 전체, DEPT: 소속 부서, SELF: 본인)',
    role_type_code VARCHAR(20) NOT NULL DEFAULT 'BIZ' COMMENT '역할 구분(SYS: 시스템관리자, BIZ: 업무·직책)',
    prio_ord INT NOT NULL DEFAULT 100 COMMENT '권한 우선순위(숫자가 낮을수록 우선 적용)',
    act_read_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '기본 조회(Read) 권한',
    act_create_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '기본 등록(Create) 권한',
    act_update_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '기본 수정(Update) 권한',
    act_delete_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '기본 삭제(Delete) 권한',
    act_appr_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '결재·검토 승인/반려 권한',
    act_excel_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '목록 엑셀 다운로드 권한',
    act_unmask_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '개인정보 마스킹 해제 권한(사유 입력 필수)',
    sys_dflt_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '시스템 기본 역할 여부(Y 면 삭제·중지 차단)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '권한그룹 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '권한그룹 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    CONSTRAINT pk_tb_author_grp PRIMARY KEY (author_grp_id),
    CONSTRAINT uk_tb_author_grp_code UNIQUE (sys_id, author_grp_code),
    KEY ix_tb_author_grp_sys_use (sys_id, use_yn),
    CONSTRAINT ck_author_grp_type CHECK (role_type_code IN ('SYS', 'BIZ')),
    CONSTRAINT ck_author_grp_prio CHECK (prio_ord BETWEEN 1 AND 9999),
    CONSTRAINT ck_author_grp_acts CHECK (act_read_yn IN ('Y','N') AND act_create_yn IN ('Y','N') AND act_update_yn IN ('Y','N') AND act_delete_yn IN ('Y','N') AND act_appr_yn IN ('Y','N') AND act_excel_yn IN ('Y','N') AND act_unmask_yn IN ('Y','N') AND sys_dflt_yn IN ('Y','N')),
    CONSTRAINT fk_tb_author_grp_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='권한그룹 정보';

CREATE TABLE IF NOT EXISTS tb_user_author (
    user_author_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '사용자·권한그룹 매핑 고유 식별자(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '권한그룹을 부여받은 사용자 식별자(tb_user.user_id 참조)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '권한 적용 시스템 식별자(tb_sys.sys_id 참조)',
    author_grp_id BIGINT UNSIGNED NOT NULL COMMENT '사용자에게 부여한 권한그룹 식별자(tb_author_grp.author_grp_id 참조)',
    valid_from DATE NULL COMMENT '권한 유효 시작일(NULL이면 즉시 적용)',
    valid_to DATE NULL COMMENT '권한 유효 종료일(NULL이면 무기한)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '사용자·권한그룹 매핑 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '권한그룹 최초 부여자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    grant_reason VARCHAR(500) NULL COMMENT '부여 사유(개인 예외 권한)',
    data_scope_code VARCHAR(20) NULL COMMENT '열람범위 재지정(ALL/DIV/DEPT/SELF, NULL 이면 권한그룹 기본값)',
    expire_logged_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '만료 감사 기록 여부(만료 배치 멱등용)',
    CONSTRAINT pk_tb_user_author PRIMARY KEY (user_author_id),
    CONSTRAINT uk_tb_user_author UNIQUE (user_id, author_grp_id),
    KEY ix_tb_user_author_user_sys (user_id, sys_id),
    KEY ix_tb_user_author_valid_to (valid_to, user_id),
    CONSTRAINT fk_tb_user_author_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_user_author_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_user_author_grp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='사용자별 권한 매핑';

CREATE TABLE IF NOT EXISTS tb_menu (
    menu_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '메뉴 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '메뉴가 속한 시스템 식별자(tb_sys.sys_id 참조)',
    parent_menu_id BIGINT UNSIGNED NULL COMMENT '상위 메뉴 식별자(tb_menu.menu_id 참조, 최상위 메뉴는 NULL)',
    menu_code VARCHAR(20) NOT NULL COMMENT '메뉴 업무 코드(시스템별 중복 불가)',
    menu_nm VARCHAR(100) NOT NULL COMMENT '화면에 표시하는 메뉴명',
    menu_type_code VARCHAR(20) NOT NULL DEFAULT 'main' COMMENT '메뉴 유형 코드(group: 분류폴더, main: 기본화면, popup: 팝업·숨김화면, link: 외부링크)',
    menu_url VARCHAR(255) NULL COMMENT '메뉴 선택 시 이동할 화면 URL(분류 메뉴는 NULL 허용)',
    icon_code VARCHAR(50) NULL COMMENT '메뉴 아이콘 코드(화면 아이콘 식별값, 영소문자·숫자·하이픈)',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '동일 상위 메뉴 내 표시 순서(오름차순)',
    display_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '메뉴 표시 여부(Y: 표시, N: 숨김)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '메뉴 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '메뉴 정보 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    menu_desc VARCHAR(300) NULL COMMENT '메뉴 설명',
    sys_menu_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '시스템 메뉴 잠금 여부(Y/N, Y 이면 삭제·미사용·이동 금지)',
    version INT NOT NULL DEFAULT 0 COMMENT '낙관적 잠금 버전(메뉴 관리 신규 API 전용)',
    portal_type_code VARCHAR(20) NOT NULL DEFAULT 'USER' COMMENT '포털 구분(ADMIN 관리자, USER 일반, DEV 개발자)',
    supp_read_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '화면 지원 버튼: 조회',
    supp_create_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '화면 지원 버튼: 등록',
    supp_update_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '화면 지원 버튼: 수정',
    supp_delete_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '화면 지원 버튼: 삭제',
    supp_excel_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '화면 지원 버튼: 엑셀',
    CONSTRAINT pk_tb_menu PRIMARY KEY (menu_id),
    CONSTRAINT uk_tb_menu_code UNIQUE (sys_id, menu_code),
    KEY ix_tb_menu_parent_sort (sys_id, parent_menu_id, sort_ordr),
    CONSTRAINT ck_menu_portal CHECK (portal_type_code IN ('ADMIN','USER','DEV')),
    CONSTRAINT ck_menu_supp CHECK (supp_read_yn IN ('Y','N') AND supp_create_yn IN ('Y','N') AND supp_update_yn IN ('Y','N') AND supp_delete_yn IN ('Y','N') AND supp_excel_yn IN ('Y','N')),
    CONSTRAINT fk_tb_menu_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_menu_parent FOREIGN KEY (parent_menu_id) REFERENCES tb_menu (menu_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='메뉴 정보';

CREATE TABLE IF NOT EXISTS tb_prog (
    prog_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '프로그램·API 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 고유 식별자(tb_sys.sys_id 참조)',
    prog_code VARCHAR(50) NOT NULL COMMENT '프로그램·API 업무 코드(시스템 내 중복 불가)',
    prog_nm VARCHAR(100) NOT NULL COMMENT '프로그램·API의 기능을 나타내는 명칭',
    prog_url VARCHAR(255) NOT NULL COMMENT '프로그램·API 요청 경로',
    http_method VARCHAR(10) NOT NULL COMMENT 'API 요청 HTTP 메서드(GET, POST, PUT, PATCH, DELETE 등)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '프로그램·API 사용 여부(Y: 사용, N: 미사용)',
    prog_type_cd VARCHAR(3) NOT NULL DEFAULT 'API' COMMENT '프로그램 유형(SCR 화면/API/BAT 배치)',
    biz_cd VARCHAR(10) NULL COMMENT '업무 구분 코드(FIN/SALE/PUR/LOGI/CS/HR/SYS)',
    prog_desc VARCHAR(500) NULL COMMENT '프로그램 설명',
    btn_codes VARCHAR(100) NULL COMMENT '화면 지원 버튼 코드(쉼표 구분: READ,CREATE,UPDATE,DELETE,EXCEL)',
    batch_job_id VARCHAR(100) NULL COMMENT '배치 Job/Bean ID(BAT 전용)',
    batch_cron VARCHAR(50) NULL COMMENT '배치 실행 주기 Cron(BAT 전용)',
    batch_desc VARCHAR(200) NULL COMMENT '배치 실행 설명(BAT 전용)',
    manual_run_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '배치 수동 즉시실행 허용 여부(Y/N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '프로그램·API 정보 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    CONSTRAINT pk_tb_prog PRIMARY KEY (prog_id),
    CONSTRAINT uk_tb_prog_code UNIQUE (sys_id, prog_code),
    KEY ix_tb_prog_sys_use (sys_id, use_yn),
    CONSTRAINT ck_prog_type CHECK (prog_type_cd IN ('SCR','API','BAT')),
    CONSTRAINT ck_prog_manual CHECK (manual_run_yn IN ('Y','N')),
    CONSTRAINT fk_tb_prog_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='프로그램 및 API 관리';

CREATE TABLE IF NOT EXISTS tb_prog_api_map (
    map_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '화면·API 보안 매핑 ID(PK)',
    prog_id BIGINT UNSIGNED NOT NULL COMMENT '화면 프로그램 ID(tb_prog)',
    http_method VARCHAR(10) NOT NULL COMMENT 'HTTP 메서드(GET/POST/PUT/PATCH/DELETE)',
    api_path VARCHAR(200) NOT NULL COMMENT '백엔드 REST API 경로(Ant Pattern)',
    action_cd VARCHAR(20) NOT NULL COMMENT '요구 행위 권한(READ/CREATE/UPDATE/DELETE/EXCEL)',
    audit_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '감사로그 기록 여부(Y/N)',
    sort_no INT NOT NULL DEFAULT 0 COMMENT '표시 순서',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    CONSTRAINT pk_tb_prog_api_map PRIMARY KEY (map_id),
    KEY ix_prog_api_map_prog (prog_id, sort_no),
    CONSTRAINT ck_prog_api_map_audit CHECK (audit_yn IN ('Y','N')),
    CONSTRAINT ck_prog_api_map_action CHECK (action_cd IN ('READ','CREATE','UPDATE','DELETE','EXCEL')),
    CONSTRAINT ck_prog_api_map_method CHECK (http_method IN ('GET','POST','PUT','PATCH','DELETE')),
    CONSTRAINT fk_prog_api_map_prog FOREIGN KEY (prog_id) REFERENCES tb_prog (prog_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='화면 프로그램의 백엔드 API 보안 매핑';

CREATE TABLE IF NOT EXISTS tb_author_menu (
    author_menu_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '권한그룹·메뉴 접근권한 고유 식별자(PK)',
    author_grp_id BIGINT UNSIGNED NOT NULL COMMENT '접근권한을 부여할 권한그룹 식별자(tb_author_grp.author_grp_id 참조)',
    menu_id BIGINT UNSIGNED NOT NULL COMMENT '접근권한 적용 메뉴 식별자(tb_menu.menu_id 참조)',
    inquire_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '메뉴 조회 권한 여부(Y: 허용, N: 불허)',
    create_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '메뉴 등록 권한 여부(Y: 허용, N: 불허)',
    update_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '메뉴 수정 권한 여부(Y: 허용, N: 불허)',
    delete_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '메뉴 삭제 권한 여부(Y: 허용, N: 불허)',
    export_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '메뉴 엑셀/파일 다운로드 권한 여부(Y: 허용, N: 불허)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '권한그룹·메뉴 접근권한 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '접근권한 최초 설정자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '접근권한 최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    CONSTRAINT pk_tb_author_menu PRIMARY KEY (author_menu_id),
    CONSTRAINT uk_tb_author_menu UNIQUE (author_grp_id, menu_id),
    KEY ix_tb_author_menu_menu (menu_id),
    CONSTRAINT fk_tb_author_menu_grp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_author_menu_menu FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='권한그룹별 메뉴 접근 권한';

CREATE TABLE IF NOT EXISTS tb_author_prog (
    author_prog_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '권한그룹·API 매핑 고유 식별자(PK)',
    author_grp_id BIGINT UNSIGNED NOT NULL COMMENT '권한그룹 고유 식별자(tb_author_grp.author_grp_id 참조)',
    prog_id BIGINT UNSIGNED NOT NULL COMMENT '프로그램·API 고유 식별자(tb_prog.prog_id 참조)',
    access_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT 'API 접근 허용 여부(Y: 허용, N: 불허)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 식별값',
    CONSTRAINT pk_tb_author_prog PRIMARY KEY (author_prog_id),
    CONSTRAINT uk_tb_author_prog UNIQUE (author_grp_id, prog_id),
    KEY ix_tb_author_prog_prog (prog_id),
    CONSTRAINT fk_tb_author_prog_grp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_author_prog_prog FOREIGN KEY (prog_id) REFERENCES tb_prog (prog_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='권한그룹별 API 접근 권한';

CREATE TABLE IF NOT EXISTS tb_menu_prog (
    menu_prog_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '메뉴·API 매핑 고유 식별자(PK)',
    menu_id BIGINT UNSIGNED NOT NULL COMMENT '메뉴 고유 식별자(tb_menu.menu_id 참조)',
    prog_id BIGINT UNSIGNED NOT NULL COMMENT '프로그램·API 고유 식별자(tb_prog.prog_id 참조)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 식별값',
    CONSTRAINT pk_tb_menu_prog PRIMARY KEY (menu_prog_id),
    CONSTRAINT uk_tb_menu_prog UNIQUE (menu_id, prog_id),
    KEY ix_tb_menu_prog_prog (prog_id),
    CONSTRAINT fk_tb_menu_prog_menu FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_menu_prog_prog FOREIGN KEY (prog_id) REFERENCES tb_prog (prog_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='메뉴별 호출 API 연결 정보';

CREATE TABLE IF NOT EXISTS tb_cmmn_code_grp (
    code_grp_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '공통코드 그룹 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '소속 시스템 식별자(tb_sys.sys_id 참조)',
    code_grp_code VARCHAR(30) NOT NULL COMMENT '공통코드 그룹 업무 코드(시스템 내 중복 불가)',
    code_grp_nm VARCHAR(100) NOT NULL COMMENT '공통코드 그룹명',
    code_grp_desc VARCHAR(500) NULL COMMENT '코드그룹의 목적 및 상세코드 운영 기준 설명',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '코드그룹 사용 여부(Y: 사용, N: 미사용)',
    attr_1_nm VARCHAR(50) NULL COMMENT '확장속성 1 용도(상세코드 attr_1 의 의미)',
    attr_2_nm VARCHAR(50) NULL COMMENT '확장속성 2 용도',
    attr_3_nm VARCHAR(50) NULL COMMENT '확장속성 3 용도',
    attr_4_nm VARCHAR(50) NULL COMMENT '확장속성 4 용도',
    attr_5_nm VARCHAR(50) NULL COMMENT '확장속성 5 용도',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '코드그룹 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    sys_type_code VARCHAR(20) NULL COMMENT '시스템 구분(공통코드가 속한 업무 영역)',
    CONSTRAINT pk_tb_cmmn_code_grp PRIMARY KEY (code_grp_id),
    CONSTRAINT uk_tb_cmmn_code_grp UNIQUE (sys_id, code_grp_code),
    KEY ix_tb_cmmn_code_grp_use (sys_id, use_yn),
    CONSTRAINT fk_tb_cmmn_code_grp_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='공통코드 그룹';

CREATE TABLE IF NOT EXISTS tb_cmmn_code (
    cmmn_code_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '공통코드 상세 고유 식별자(PK)',
    code_grp_id BIGINT UNSIGNED NOT NULL COMMENT '소속 코드그룹 식별자(tb_cmmn_code_grp.code_grp_id 참조)',
    code_val VARCHAR(30) NOT NULL COMMENT '업무 데이터에 저장하는 상세코드 값(코드그룹 내 중복 불가)',
    code_nm VARCHAR(100) NOT NULL COMMENT '상세코드 값에 대응하는 화면 표시 명칭',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '동일 코드그룹 내 표시 순서(오름차순)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '상세코드 사용 여부(Y: 사용, N: 미사용)',
    attr_1 VARCHAR(100) NULL COMMENT '확장속성 1 값',
    attr_2 VARCHAR(100) NULL COMMENT '확장속성 2 값',
    attr_3 VARCHAR(100) NULL COMMENT '확장속성 3 값',
    attr_4 VARCHAR(100) NULL COMMENT '확장속성 4 값',
    attr_5 VARCHAR(100) NULL COMMENT '확장속성 5 값',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '상세코드 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    valid_from DATE NOT NULL DEFAULT '1900-01-01' COMMENT '유효 시작일',
    valid_to DATE NOT NULL DEFAULT '9999-12-31' COMMENT '유효 종료일',
    CONSTRAINT pk_tb_cmmn_code PRIMARY KEY (cmmn_code_id),
    CONSTRAINT uk_tb_cmmn_code UNIQUE (code_grp_id, code_val),
    KEY ix_tb_cmmn_code_sort (code_grp_id, use_yn, sort_ordr),
    CONSTRAINT ck_cmmn_code_period CHECK (valid_from <= valid_to),
    CONSTRAINT fk_tb_cmmn_code_grp FOREIGN KEY (code_grp_id) REFERENCES tb_cmmn_code_grp (code_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='공통코드 상세';

CREATE TABLE IF NOT EXISTS tb_uom_position_standard (
    cmmn_code_id BIGINT UNSIGNED NOT NULL COMMENT '공통코드 상세 ID(PK/FK)',
    code_eng_nm VARCHAR(100) NULL COMMENT '영문명',
    parent_code_id BIGINT UNSIGNED NULL COMMENT '상위 기준 공통코드 ID',
    valid_from DATE NOT NULL COMMENT '적용 시작일',
    valid_to DATE NULL COMMENT '적용 종료일',
    apply_status_code VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '적용 상태(DRAFT/PLANNED/ACTIVE/ENDED)',
    remark VARCHAR(500) NULL COMMENT '비고',
    updated_reason VARCHAR(500) NOT NULL COMMENT '최종 변경 사유',
    version BIGINT NOT NULL DEFAULT 1 COMMENT '동시 수정 확인 버전',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 등록 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 등록자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자',
    CONSTRAINT pk_tb_uom_position_standard PRIMARY KEY (cmmn_code_id),
    KEY ix_tb_uom_position_standard_parent (parent_code_id),
    KEY ix_tb_uom_position_standard_period (apply_status_code, valid_from, valid_to),
    CONSTRAINT ck_tb_uom_position_standard_status CHECK (apply_status_code IN ('DRAFT', 'PLANNED', 'ACTIVE', 'ENDED')),
    CONSTRAINT ck_tb_uom_position_standard_period CHECK (valid_to IS NULL OR valid_to >= valid_from),
    CONSTRAINT fk_tb_uom_position_standard_code FOREIGN KEY (cmmn_code_id) REFERENCES tb_cmmn_code (cmmn_code_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_uom_position_standard_parent FOREIGN KEY (parent_code_id) REFERENCES tb_cmmn_code (cmmn_code_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='직급·직책·직무·직군 기준 부가정보';

CREATE TABLE IF NOT EXISTS tb_uom_position_standard_sys (
    cmmn_code_id BIGINT UNSIGNED NOT NULL COMMENT '공통코드 상세 ID',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '적용 시스템 ID',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '등록 일시',
    created_by VARCHAR(50) NULL COMMENT '등록자',
    CONSTRAINT pk_tb_uom_position_standard_sys PRIMARY KEY (cmmn_code_id, sys_id),
    CONSTRAINT fk_tb_uom_position_standard_sys_code FOREIGN KEY (cmmn_code_id) REFERENCES tb_cmmn_code (cmmn_code_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_uom_position_standard_sys_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='직급·직책 기준 적용 시스템 매핑';

CREATE TABLE IF NOT EXISTS tb_uom_position_standard_his (
    history_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '변경 이력 ID(PK)',
    cmmn_code_id BIGINT UNSIGNED NULL COMMENT '공통코드 상세 ID(삭제 후에도 이력 유지)',
    category_code VARCHAR(20) NOT NULL COMMENT '기준 구분',
    code_val VARCHAR(30) NOT NULL COMMENT '기준 코드',
    action_code VARCHAR(20) NOT NULL COMMENT '변경 유형(CREATE/UPDATE/DELETE/USE/ORDER/DRAFT)',
    change_reason VARCHAR(500) NOT NULL COMMENT '변경 사유',
    before_data TEXT NULL COMMENT '변경 전 스냅샷(JSON)',
    after_data TEXT NULL COMMENT '변경 후 스냅샷(JSON)',
    changed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    changed_by VARCHAR(50) NULL COMMENT '변경자',
    CONSTRAINT pk_tb_uom_position_standard_his PRIMARY KEY (history_id),
    KEY ix_tb_uom_position_standard_his_code (cmmn_code_id, changed_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='인사 기준정보 변경 이력';

CREATE TABLE IF NOT EXISTS tb_cmmn_msg (
    cmmn_msg_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '공통메시지 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '소속 시스템 식별자(tb_sys.sys_id 참조)',
    msg_code VARCHAR(50) NOT NULL COMMENT '메시지 업무 코드(시스템·언어 코드 조합 중복 불가)',
    lang_code VARCHAR(10) NOT NULL DEFAULT 'ko' COMMENT '메시지 언어 코드(예: ko, en)',
    msg_cntnt VARCHAR(500) NOT NULL COMMENT '해당 언어로 표시하는 안내·검증·오류 메시지 문구',
    msg_type_code VARCHAR(20) NULL COMMENT '메시지 유형 코드(INFO: 안내, WARN: 경고, ERROR: 오류)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '메시지 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '메시지 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    CONSTRAINT pk_tb_cmmn_msg PRIMARY KEY (cmmn_msg_id),
    CONSTRAINT uk_tb_cmmn_msg UNIQUE (sys_id, msg_code, lang_code),
    KEY ix_tb_cmmn_msg_lookup (msg_code, lang_code, use_yn),
    CONSTRAINT fk_tb_cmmn_msg_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='공통 메시지 관리';

CREATE TABLE IF NOT EXISTS tb_file_policy (
    file_policy_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '파일 업로드 정책 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '파일 정책 적용 시스템 식별자(tb_sys.sys_id 참조)',
    policy_code VARCHAR(30) NOT NULL COMMENT '파일 정책 업무 코드(시스템 내 중복 불가)',
    policy_nm VARCHAR(100) NOT NULL COMMENT '파일 정책명',
    max_file_size_bytes BIGINT NOT NULL DEFAULT 10485760 COMMENT '업로드 파일 최대 허용 용량(단위: 바이트)',
    max_file_count INT NOT NULL DEFAULT 10 COMMENT '업로드 최대 허용 파일 개수',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '파일 업로드 정책 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '파일 업로드 정책 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    CONSTRAINT pk_tb_file_policy PRIMARY KEY (file_policy_id),
    CONSTRAINT uk_tb_file_policy_code UNIQUE (sys_id, policy_code),
    CONSTRAINT fk_tb_file_policy_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='파일 업로드 정책';

CREATE TABLE IF NOT EXISTS tb_file_grp (
    file_grp_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '파일 그룹 고유 식별자(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 고유 식별자(tb_sys.sys_id 참조)',
    ref_type VARCHAR(50) NOT NULL COMMENT '연결 업무 유형 코드(NOTICE, ORDER 등)',
    ref_id VARCHAR(100) NOT NULL COMMENT '연결 업무 데이터 식별값',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 식별값',
    CONSTRAINT pk_tb_file_grp PRIMARY KEY (file_grp_id),
    KEY ix_tb_file_grp_ref (ref_type, ref_id),
    CONSTRAINT fk_tb_file_grp_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='파일 그룹';

CREATE TABLE IF NOT EXISTS tb_file (
    file_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '첨부파일 고유 식별자(PK)',
    file_grp_id BIGINT UNSIGNED NOT NULL COMMENT '소속 파일 그룹 식별자(tb_file_grp.file_grp_id 참조)',
    file_sort_ordr INT NOT NULL DEFAULT 1 COMMENT '동일 파일 그룹 내 표시 순서(오름차순)',
    orgnl_file_nm VARCHAR(255) NOT NULL COMMENT '사용자가 업로드한 원본 파일명',
    srvr_file_nm VARCHAR(255) NOT NULL COMMENT '파일 저장소에 실제 저장하는 서버 파일명',
    storage_provider VARCHAR(30) NOT NULL DEFAULT 'LOCAL' COMMENT '파일 저장소 유형(LOCAL, NAS, S3 등)',
    storage_key VARCHAR(500) NOT NULL COMMENT '저장소 내 고유 객체 키 또는 상대 경로',
    file_path VARCHAR(500) NULL COMMENT '서버 물리 파일 저장 경로',
    file_sz_cnt BIGINT NOT NULL COMMENT '실제 저장 파일 크기(단위: 바이트)',
    file_extn VARCHAR(10) NOT NULL COMMENT '파일 확장자',
    mime_type VARCHAR(100) NULL COMMENT '파일 MIME 타입',
    sha256_hash CHAR(64) NULL COMMENT '파일 무결성 확인용 SHA-256 해시',
    file_status_code VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '파일 처리 상태 코드(ACTIVE, QUARANTINE, DELETED)',
    del_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '파일 논리삭제 여부(Y: 삭제, N: 정상)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '첨부파일 메타데이터 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '파일 등록자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    scan_status_code VARCHAR(20) NOT NULL DEFAULT 'NONE' COMMENT '악성코드 검사 상태(NONE 미검사, PENDING 대기, CLEAN 정상, INFECTED 감염)',
    thumb_path VARCHAR(500) NULL COMMENT '썸네일 저장 경로(갤러리 사진·영상, 웹 루트 밖 상대 경로)',
    dwn_cnt INT NOT NULL DEFAULT 0 COMMENT '누적 다운로드 횟수',
    dwn_hist_json TEXT NULL COMMENT '최근 다운로드·반출 이력 JSON(감사 로그 연동 키, 개인정보 최소화)',
    CONSTRAINT pk_tb_file PRIMARY KEY (file_id),
    KEY ix_tb_file_grp_order (file_grp_id, del_yn, file_sort_ordr),
    CONSTRAINT ck_file_scan CHECK (scan_status_code IN ('NONE','PENDING','CLEAN','INFECTED')),
    CONSTRAINT fk_tb_file_grp FOREIGN KEY (file_grp_id) REFERENCES tb_file_grp (file_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='파일 첨부 정보';

CREATE TABLE IF NOT EXISTS tb_ntcn_tmpl (
    ntcn_tmpl_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '알림 템플릿 고유 식별자(PK)',
    tmpl_code VARCHAR(30) NOT NULL COMMENT '알림 템플릿 업무 코드',
    tmpl_nm VARCHAR(100) NOT NULL COMMENT '알림 템플릿명',
    send_type_code VARCHAR(20) NOT NULL COMMENT '알림 발송 채널 코드(SMS: 문자, EMAIL: 이메일, PUSH: 푸시)',
    lang_code VARCHAR(10) NOT NULL DEFAULT 'ko' COMMENT '템플릿 언어 코드(ko, en 등)',
    subject_tmpl VARCHAR(255) NULL COMMENT '알림 제목 템플릿(이메일/푸시 제목용)',
    tmpl_cntnt TEXT NOT NULL COMMENT '알림 본문 템플릿(치환 변수 문법 포함)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '알림 템플릿 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '알림 템플릿 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    urgent_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '긴급 알림 여부',
    biz_cat_code VARCHAR(20) NULL COMMENT '업무 분류(APPR 결재, ATT 근태, LEAVE 휴가, CAL 일정, SVC 서비스, STD 표준, BRD 게시판)',
    link_url_pat VARCHAR(200) NULL COMMENT '알림 이동 링크 패턴(예: /user/apr/box-wait)',
    channel_body_json TEXT NULL COMMENT '채널별(WEB, MAIL, SMS, PUSH) 사용 여부·제목·본문·옵션 JSON(NULL 이면 send_type_code·subject_tmpl·tmpl_cntnt 단일 채널)',
    CONSTRAINT pk_tb_ntcn_tmpl PRIMARY KEY (ntcn_tmpl_id),
    CONSTRAINT uk_tb_ntcn_tmpl_code UNIQUE (tmpl_code, lang_code),
    CONSTRAINT ck_ntcn_tmpl_urgent CHECK (urgent_yn IN ('Y','N')),
    CONSTRAINT ck_ntcn_tmpl_biz CHECK (biz_cat_code IS NULL OR biz_cat_code IN ('APPR', 'ATT', 'LEAVE', 'CAL', 'SVC', 'STD', 'BRD'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='알림 템플릿 관리';

CREATE TABLE IF NOT EXISTS tb_ntcn_his (
    ntcn_his_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '알림 발송 이력 고유 식별자(PK)',
    ntcn_tmpl_id BIGINT UNSIGNED NULL COMMENT '사용한 알림 템플릿 식별자(tb_ntcn_tmpl.ntcn_tmpl_id 참조)',
    receiver_id BIGINT UNSIGNED NULL COMMENT '알림 수신 사용자 식별자(tb_user.user_id 참조)',
    receiver_addr VARCHAR(255) NOT NULL COMMENT '수신자 주소(이메일 주소, 휴대폰 번호 또는 디바이스 토큰)',
    send_type_code VARCHAR(20) NOT NULL COMMENT '실제 알림 발송 채널 코드(SMS, EMAIL, PUSH)',
    send_status_code VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '알림 발송 상태 코드(SUCCESS, FAIL, PENDING)',
    subject_snapshot VARCHAR(255) NULL COMMENT '발송 시점 치환 완료된 제목 스냅샷',
    content_snapshot TEXT NULL COMMENT '발송 시점 치환 완료된 본문 스냅샷',
    request_id VARCHAR(64) NULL COMMENT '외부 발송 연계 요청 추적 ID',
    sent_at DATETIME(3) NULL COMMENT '실제 발송 완료 일시(밀리초)',
    err_desc VARCHAR(500) NULL COMMENT '알림 발송 실패 원인 또는 연계 오류 설명',
    category_code VARCHAR(20) NULL COMMENT '알림함 분류(APPROVAL/LEAVE/SERVICE/NOTICE/BOARD, 알림 설정 기준)',
    link_path VARCHAR(200) NULL COMMENT '알림함에서 이동할 앱 내부 경로(예: /portal/approval)',
    read_at DATETIME(3) NULL COMMENT '수신자 확인 일시(NULL=미확인)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '알림 발송 이력 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '알림 요청자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '발송 상태 등 최종 변경 일시(자동 갱신, 밀리초)',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    ref_doc_id VARCHAR(30) NULL COMMENT '연계 원천 문서 ID(결재 문서·신청 번호 등)',
    CONSTRAINT pk_tb_ntcn_his PRIMARY KEY (ntcn_his_id),
    KEY ix_tb_ntcn_his_receiver_date (receiver_id, created_at),
    KEY ix_tb_ntcn_his_status_date (send_status_code, created_at),
    KEY ix_ntcn_his_inbox (receiver_id, read_at, created_at),
    CONSTRAINT fk_tb_ntcn_his_tmpl FOREIGN KEY (ntcn_tmpl_id) REFERENCES tb_ntcn_tmpl (ntcn_tmpl_id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_ntcn_his_receiver FOREIGN KEY (receiver_id) REFERENCES tb_user (user_id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='알림 발송 이력';

CREATE TABLE IF NOT EXISTS tb_sys_log (
    log_seq BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '통합 로그 일련번호(PK)',
    sys_id BIGINT UNSIGNED NULL COMMENT '시스템 ID(tb_sys 참조)',
    log_cat_cd VARCHAR(20) NOT NULL DEFAULT 'ERR' COMMENT '로그 분류(ACCESS 접속/PII 개인정보 접근/ERR 요청·오류/AUDIT 조치 이력/DEV_TRACE 개발 추적)',
    log_type_code VARCHAR(20) NOT NULL COMMENT '분류별 구분(ERR: START/END/ERROR, ACCESS: LOGIN/LOGOUT, PII: VIEW/EXPORT 등, AUDIT: ACTION)',
    user_id BIGINT UNSIGNED NULL COMMENT '대상 사용자 ID(tb_user 참조, 미등록 계정 로그인 실패 시 NULL)',
    login_id VARCHAR(50) NULL COMMENT '로그인 시도 계정 ID(ACCESS)',
    menu_id BIGINT UNSIGNED NULL COMMENT '접근 메뉴 ID(PII)',
    target_type VARCHAR(50) NULL COMMENT '조회 대상 업무 유형(PII: USER/CUSTOMER 등)',
    target_id VARCHAR(100) NULL COMMENT '조회 대상 식별값(PII)',
    purpose_desc VARCHAR(255) NULL COMMENT '조회·다운로드 업무 목적(PII)',
    result_code VARCHAR(20) NULL COMMENT '처리 결과 코드(SUCCESS/FAIL, ACCESS·PII)',
    trace_id VARCHAR(64) NULL COMMENT '요청 추적 ID',
    error_code VARCHAR(50) NULL COMMENT '애플리케이션 오류 코드(ERR)',
    exception_class VARCHAR(255) NULL COMMENT '발생 예외 클래스명(ERR)',
    req_url VARCHAR(255) NULL COMMENT '요청 URL(ERR)',
    http_method VARCHAR(10) NULL COMMENT 'HTTP 메서드(ERR)',
    http_status INT NULL COMMENT 'HTTP 응답 상태 코드(ERR)',
    elapsed_ms BIGINT NULL COMMENT '요청 처리 시간 ms(ERR)',
    connect_ip VARCHAR(45) NULL COMMENT '접속 클라이언트 IP',
    user_agent VARCHAR(500) NULL COMMENT '접속 User-Agent(ACCESS)',
    log_cntnt TEXT NULL COMMENT '오류 상세·스택 추적 내용(ERR)',
    process_status_code VARCHAR(20) NULL COMMENT '조치 상태(OPEN/IN_PROGRESS/CLOSED/IGNORED, ERR·AUDIT)',
    process_memo VARCHAR(1000) NULL COMMENT '운영자 조치 메모(ERR·AUDIT)',
    action_version BIGINT NOT NULL DEFAULT 0 COMMENT '조치 변경 버전(ERR 최신 버전, AUDIT 저장 버전)',
    parent_log_seq BIGINT UNSIGNED NULL COMMENT '상위 로그 일련번호(AUDIT 조치 → ERR 오류 로그)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '기록 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '기록 주체 로그인 ID 또는 시스템 작업자',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자',
    CONSTRAINT pk_tb_sys_log PRIMARY KEY (log_seq),
    CONSTRAINT uk_sys_log_action_version UNIQUE (parent_log_seq, action_version),
    KEY ix_tb_sys_log_cat_date (log_cat_cd, created_at),
    KEY ix_tb_sys_log_status (process_status_code, created_at),
    KEY ix_tb_sys_log_trace (trace_id),
    KEY ix_tb_sys_log_user_date (user_id, created_at),
    KEY ix_tb_sys_log_login_date (login_id, created_at),
    KEY ix_tb_sys_log_target_date (target_type, target_id, created_at),
    CONSTRAINT ck_sys_log_cat CHECK (log_cat_cd IN ('ACCESS','PII','ERR','AUDIT','DEV_TRACE')),
    CONSTRAINT fk_tb_sys_log_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_sys_log_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_sys_log_menu FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_sys_log_parent FOREIGN KEY (parent_log_seq) REFERENCES tb_sys_log (log_seq) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_user_author_his (
    user_author_his_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '사용자 권한 변경 이력 ID(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '대상 사용자 ID',
    sys_id BIGINT UNSIGNED NULL COMMENT '시스템 ID',
    author_grp_id BIGINT UNSIGNED NULL COMMENT '권한그룹 ID',
    user_author_id BIGINT UNSIGNED NULL COMMENT '대상 매핑 ID(tb_user_author; 회수 시 삭제될 수 있어 FK 없음)',
    action_code VARCHAR(20) NOT NULL COMMENT '변경 유형(GRANT/UPDATE_PERIOD/REVOKE)',
    valid_from DATE NULL COMMENT '변경 후 유효 시작일',
    valid_to DATE NULL COMMENT '변경 후 유효 종료일',
    prev_valid_from DATE NULL COMMENT '변경 전 유효 시작일(기간변경·회수 시)',
    prev_valid_to DATE NULL COMMENT '변경 전 유효 종료일(기간변경·회수 시)',
    change_reason VARCHAR(500) NULL COMMENT '변경 사유(요청 사유)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 처리 일시',
    created_by VARCHAR(50) NULL COMMENT '변경 처리자 ID',
    CONSTRAINT pk_tb_user_author_his PRIMARY KEY (user_author_his_id),
    KEY ix_tb_user_author_his_user (user_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='사용자 권한 변경 이력';

CREATE TABLE IF NOT EXISTS tb_user_group (
    user_group_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '사용자그룹 고유 식별자(PK)',
    group_code VARCHAR(30) NOT NULL COMMENT '그룹 업무 코드(전체 유일)',
    group_nm VARCHAR(100) NOT NULL COMMENT '화면에 표시하는 그룹명',
    group_type_code VARCHAR(20) NOT NULL COMMENT '그룹 유형 코드(업무/프로젝트/부서 등)',
    parent_group_id BIGINT UNSIGNED NULL COMMENT '상위 그룹 식별자(tb_user_group.user_group_id, 최상위는 NULL)',
    group_desc VARCHAR(500) NULL COMMENT '그룹 설명',
    valid_from DATE NULL COMMENT '그룹 적용 시작일',
    valid_to DATE NULL COMMENT '그룹 적용 종료일(무기한은 NULL)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '그룹 사용 여부(Y: 사용, N: 미사용)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '그룹 최초 생성 일시(밀리초)',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 로그인 ID 또는 시스템 작업자 식별값',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 로그인 ID 또는 시스템 작업자 식별값',
    biz_div_code VARCHAR(30) NULL COMMENT '업무구분(FIN/SALE/PUR/LOGI/CS/HR 등)',
    sync_rule_json TEXT NULL COMMENT '인사연동(ORG) 편입규칙 JSON',
    last_sync_at DATETIME(3) NULL COMMENT '최근 동기화 일시',
    version INT NOT NULL DEFAULT 0 COMMENT '낙관적 잠금 버전(원스톱 저장·삭제·동기화)',
    CONSTRAINT pk_tb_user_group PRIMARY KEY (user_group_id),
    CONSTRAINT uk_tb_user_group_code UNIQUE (group_code),
    CONSTRAINT fk_tb_user_group_parent FOREIGN KEY (parent_group_id) REFERENCES tb_user_group (user_group_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='사용자그룹';

CREATE TABLE IF NOT EXISTS tb_user_group_member (
    user_group_member_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '그룹 구성원 ID(PK)',
    user_group_id BIGINT UNSIGNED NOT NULL COMMENT '사용자그룹 ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '사용자 ID',
    group_role_code VARCHAR(20) NULL COMMENT '그룹 내 역할 코드(OWNER/MANAGER/MEMBER)',
    valid_from DATE NULL COMMENT '구성원 적용 시작일',
    valid_to DATE NULL COMMENT '구성원 적용 종료일(종료 시 설정)',
    change_reason VARCHAR(500) NULL COMMENT '최근 변경 사유',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    join_type_code VARCHAR(10) NOT NULL DEFAULT 'MAN' COMMENT '편입 구분(AUTO 인사연동 동기화, MAN 수동)',
    join_reason VARCHAR(200) NULL COMMENT '편입 사유',
    CONSTRAINT pk_tb_user_group_member PRIMARY KEY (user_group_member_id),
    KEY ix_tb_ugm_group (user_group_id, valid_to),
    KEY ix_tb_ugm_user (user_id),
    KEY ix_tb_ugm_period (user_group_id, user_id, valid_from, valid_to),
    CONSTRAINT fk_tb_ugm_group FOREIGN KEY (user_group_id) REFERENCES tb_user_group (user_group_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_ugm_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='사용자그룹 구성원';

CREATE TABLE IF NOT EXISTS tb_user_group_auth (
    user_group_auth_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '그룹 권한연계 ID(PK)',
    user_group_id BIGINT UNSIGNED NOT NULL COMMENT '사용자그룹 ID',
    author_grp_id BIGINT UNSIGNED NOT NULL COMMENT '권한그룹 ID(tb_author_grp)',
    data_scope_code VARCHAR(20) NULL COMMENT '데이터 범위 코드(ALL/DEPT/SELF 등)',
    valid_from DATE NULL COMMENT '연계 적용 시작일',
    valid_to DATE NULL COMMENT '연계 적용 종료일(종료 시 설정)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_user_group_auth PRIMARY KEY (user_group_auth_id),
    KEY ix_tb_uga_group (user_group_id, valid_to),
    CONSTRAINT fk_tb_uga_group FOREIGN KEY (user_group_id) REFERENCES tb_user_group (user_group_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_uga_authgrp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='사용자그룹 권한연계';

CREATE TABLE IF NOT EXISTS tb_file_policy_ext (
    file_policy_ext_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '파일 정책 허용 확장자 ID(PK)',
    file_policy_id BIGINT UNSIGNED NOT NULL COMMENT '파일 정책 ID(tb_file_policy)',
    file_extn VARCHAR(10) NOT NULL COMMENT '허용 확장자(소문자, 점 제외)',
    mime_type VARCHAR(100) NULL COMMENT '허용 MIME 타입(선택)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_file_policy_ext PRIMARY KEY (file_policy_ext_id),
    CONSTRAINT uk_tb_file_policy_ext UNIQUE (file_policy_id, file_extn),
    CONSTRAINT fk_tb_file_policy_ext_policy FOREIGN KEY (file_policy_id) REFERENCES tb_file_policy (file_policy_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_board (
    board_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '게시판 ID(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 ID',
    board_code VARCHAR(30) NOT NULL COMMENT '게시판 코드',
    board_nm VARCHAR(100) NOT NULL COMMENT '게시판명',
    board_desc VARCHAR(500) NULL COMMENT '게시판 설명',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(Y/N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    board_type_code VARCHAR(20) NOT NULL DEFAULT 'GENERAL' COMMENT '게시판 유형(NOTICE 공지, GENERAL 일반, LIBRARY 자료, FAQ)',
    read_role_code VARCHAR(20) NULL COMMENT '읽기 허용 역할 코드(NULL 이면 제한 없음)',
    write_role_code VARCHAR(20) NULL COMMENT '쓰기 허용 역할 코드(NULL 이면 제한 없음)',
    top_pin_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '상단 고정 사용 여부(Y/N)',
    cmt_use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '댓글 사용 여부(Y/N)',
    atch_use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '첨부파일 사용 여부(Y/N)',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '정렬 순서',
    scope_type_code VARCHAR(15) NOT NULL DEFAULT 'ALL' COMMENT '공개 범위(ALL 전사, DEPT 부서)',
    owner_dept_id BIGINT NULL COMMENT '운영(문의) 부서 ID(tb_dept)',
    approval_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '게시 승인 필요 여부(Y/N)',
    file_biz_type VARCHAR(30) NULL COMMENT '첨부 업로드 정책 업무유형',
    anon_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '익명 작성 허용 여부(Y/N)',
    secret_allow_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '비밀글 허용 여부(Y/N)',
    pin_max INT NULL COMMENT '상단 고정 상한(1~10)',
    new_days INT NOT NULL DEFAULT 3 COMMENT 'NEW 표시 일수(0~30)',
    category_grp_code VARCHAR(50) NULL COMMENT '말머리 공통코드 그룹',
    category_req_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '말머리 필수 여부(Y/N)',
    tpl_title VARCHAR(250) NULL COMMENT '작성 양식 제목',
    tpl_body TEXT NULL COMMENT '작성 양식 본문(정제 HTML)',
    CONSTRAINT pk_tb_board PRIMARY KEY (board_id),
    CONSTRAINT uk_tb_board_code UNIQUE (sys_id, board_code),
    CONSTRAINT ck_board_flags CHECK (top_pin_yn IN ('Y', 'N') AND cmt_use_yn IN ('Y', 'N') AND atch_use_yn IN ('Y', 'N')),
    CONSTRAINT fk_tb_board_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_board_owner_dept FOREIGN KEY (owner_dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_board_post (
    post_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '게시물 ID(PK)',
    board_id BIGINT UNSIGNED NOT NULL COMMENT '게시판 ID',
    post_title VARCHAR(200) NOT NULL COMMENT '게시물 제목',
    post_cntnt TEXT NOT NULL COMMENT '게시물 본문',
    author_id BIGINT UNSIGNED NOT NULL COMMENT '작성자 사용자 ID',
    view_cnt INT NOT NULL DEFAULT 0 COMMENT '조회수',
    comment_cnt INT NOT NULL DEFAULT 0 COMMENT '댓글 수',
    post_status_code VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '게시물 상태(NORMAL/BLIND)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    scope_code VARCHAR(15) NOT NULL DEFAULT 'ALL' COMMENT '공지 범위(ALL 전사, DEPT 부서)',
    target_dept_id BIGINT UNSIGNED NULL COMMENT '부서 공지 대상 부서 ID(tb_dept)',
    cat_nm VARCHAR(50) NULL COMMENT '말머리(긴급·인사·IT·총무 등)',
    top_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '상단 필독 고정 여부(Y/N)',
    urgent_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '긴급·중요 배지 여부(Y/N)',
    post_start_date DATE NULL COMMENT '게시 시작일',
    post_end_date DATE NULL COMMENT '게시 종료일',
    file_grp_id BIGINT UNSIGNED NULL COMMENT '첨부파일 그룹 ID(tb_file_grp)',
    meta_json TEXT NULL COMMENT '부가정보 JSON(행사: 장소·일시, 갤러리: 행사일·장소·영상 여부, relEventId)',
    capacity_cnt INT NULL COMMENT '행사 모집 정원(NULL 이면 제한 없음, 선착순 신청 검증 기준)',
    prev_status_code VARCHAR(20) NULL COMMENT '숨김·삭제 직전 상태(복구용)',
    mod_reason VARCHAR(500) NULL COMMENT '관리자 마지막 조치 사유',
    mod_by VARCHAR(50) NULL COMMENT '관리자 조치자 ID',
    mod_at DATETIME(3) NULL COMMENT '관리자 조치 일시',
    anon_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '익명 작성 여부(작성 시점 고정)',
    secret_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '비공개 글 여부(Y/N)',
    comment_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '댓글 허용 여부(Y/N)',
    CONSTRAINT ck_board_post_portal CHECK (secret_yn IN ('Y', 'N') AND comment_yn IN ('Y', 'N')),
    CONSTRAINT pk_tb_board_post PRIMARY KEY (post_id),
    KEY ix_tb_board_post_board (board_id, post_status_code, created_at),
    CONSTRAINT ck_board_post_scope CHECK (scope_code IN ('ALL', 'DEPT') AND (scope_code = 'ALL' OR target_dept_id IS NOT NULL)),
    CONSTRAINT ck_board_post_flags CHECK (top_yn IN ('Y', 'N') AND urgent_yn IN ('Y', 'N')),
    CONSTRAINT ck_board_post_period CHECK (post_start_date IS NULL OR post_end_date IS NULL OR post_start_date <= post_end_date),
    CONSTRAINT ck_board_post_capacity CHECK (capacity_cnt IS NULL OR capacity_cnt >= 1),
    CONSTRAINT fk_tb_board_post_board FOREIGN KEY (board_id) REFERENCES tb_board (board_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_board_post_author FOREIGN KEY (author_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_board_post_dept FOREIGN KEY (target_dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_board_post_file FOREIGN KEY (file_grp_id) REFERENCES tb_file_grp (file_grp_id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_board_comment (
    comment_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '댓글 ID',
    post_id BIGINT UNSIGNED NOT NULL COMMENT '게시물 ID',
    author_id BIGINT UNSIGNED NOT NULL COMMENT '작성자 사용자 ID',
    comment_cntnt VARCHAR(1000) NOT NULL COMMENT '댓글 내용',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(Y 정상, N 삭제)',
    hide_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '관리자 숨김 여부(Y/N)',
    mod_reason VARCHAR(500) NULL COMMENT '관리자 마지막 조치 사유',
    mod_by VARCHAR(50) NULL COMMENT '관리자 조치자 ID',
    mod_at DATETIME(3) NULL COMMENT '관리자 조치 일시',
    parent_comment_id BIGINT UNSIGNED NULL COMMENT '상위 댓글 ID(답글 1단계)',
    anon_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '익명 댓글 여부(Y/N)',
    CONSTRAINT ck_board_comment_anon CHECK (anon_yn IN ('Y', 'N')),
    CONSTRAINT pk_tb_board_comment PRIMARY KEY (comment_id),
    KEY ix_tb_board_comment_post (post_id, comment_id),
    CONSTRAINT ck_board_comment_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT fk_tb_board_comment_post FOREIGN KEY (post_id) REFERENCES tb_board_post (post_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_board_comment_author FOREIGN KEY (author_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- [변경 2026.12.29] 게시글 추천 : 사용자당 게시글 1건(PK 로 중복 추천 차단)
CREATE TABLE IF NOT EXISTS tb_board_post_like (
    post_id BIGINT UNSIGNED NOT NULL COMMENT '게시물 ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '추천한 사용자 ID',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '추천 일시',
    CONSTRAINT pk_tb_board_post_like PRIMARY KEY (post_id, user_id),
    CONSTRAINT fk_board_post_like_post FOREIGN KEY (post_id) REFERENCES tb_board_post (post_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='게시글 추천';
-- [변경 2026.12.29] 게시글 열람 : 조회수를 사람·날짜당 1번만 올리기 위한 마지막 열람 일시
CREATE TABLE IF NOT EXISTS tb_board_post_read (
    post_id BIGINT UNSIGNED NOT NULL COMMENT '게시물 ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '열람 사용자 ID',
    last_read_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '마지막 열람 일시',
    CONSTRAINT pk_tb_board_post_read PRIMARY KEY (post_id, user_id),
    CONSTRAINT fk_board_post_read_post FOREIGN KEY (post_id) REFERENCES tb_board_post (post_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='게시글 열람';

CREATE TABLE IF NOT EXISTS tb_board_author (
    board_id BIGINT UNSIGNED NOT NULL COMMENT '게시판 ID(PK, tb_board)',
    author_grp_id BIGINT UNSIGNED NOT NULL COMMENT '권한그룹(역할) ID(PK, tb_author_grp)',
    read_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '읽기 허용(Y/N)',
    write_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '쓰기 허용(Y/N)',
    comment_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '댓글 허용(Y/N)',
    manage_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '관리 허용(Y/N, 게시물·댓글 조치)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_board_author PRIMARY KEY (board_id, author_grp_id),
    CONSTRAINT ck_board_author_yn CHECK (read_yn IN ('Y', 'N') AND write_yn IN ('Y', 'N') AND comment_yn IN ('Y', 'N') AND manage_yn IN ('Y', 'N')),
    CONSTRAINT fk_tb_board_author_board FOREIGN KEY (board_id) REFERENCES tb_board (board_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_board_author_grp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='게시판 역할별 권한';

CREATE TABLE IF NOT EXISTS tb_personal_schedule (
    schedule_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '개인 일정 ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '소유 사용자 ID',
    kind VARCHAR(10) NOT NULL COMMENT '구분(EVENT/TODO)',
    title VARCHAR(100) NOT NULL COMMENT '제목',
    schedule_date DATE NOT NULL COMMENT '일정 날짜',
    schedule_time VARCHAR(5) NULL COMMENT '일정 시간',
    memo VARCHAR(500) NULL COMMENT '메모',
    done_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '완료 여부',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    dept_id BIGINT UNSIGNED NULL COMMENT '부서 일정의 소속 부서 ID(tb_dept, 개인 일정이면 NULL)',
    rsv_id BIGINT UNSIGNED NULL COMMENT '동시 연동된 회의실 예약 ID(tb_meet_rsv)',
    CONSTRAINT pk_tb_personal_schedule PRIMARY KEY (schedule_id),
    KEY ix_personal_schedule_user_date (user_id, schedule_date),
    CONSTRAINT ck_personal_schedule_kind CHECK (kind IN ('EVENT', 'TODO')),
    CONSTRAINT ck_personal_schedule_done CHECK (done_yn IN ('Y', 'N')),
    CONSTRAINT fk_personal_schedule_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_personal_schedule_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_personal_schedule_rsv FOREIGN KEY (rsv_id) REFERENCES tb_meet_rsv (rsv_id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_biz_calendar (
    cal_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '공휴일 ID(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 ID',
    cal_type_code VARCHAR(20) NOT NULL COMMENT '일정 구분(HOLIDAY/LEGAL_HOLIDAY/TEMPORARY_HOLIDAY/FISCAL/DEADLINE)',
    cal_nm VARCHAR(100) NOT NULL COMMENT '일정명',
    start_date DATE NOT NULL COMMENT '시작일',
    end_date DATE NOT NULL COMMENT '종료일',
    repeat_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '매년 반복 여부(Y/N)',
    remark VARCHAR(500) NULL COMMENT '설명',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_biz_calendar PRIMARY KEY (cal_id),
    KEY ix_tb_biz_calendar_period (sys_id, cal_type_code, start_date),
    CONSTRAINT fk_tb_biz_calendar_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_category (
    category_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '분류 ID(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 ID',
    category_code VARCHAR(30) NOT NULL COMMENT '분류 코드',
    parent_category_id BIGINT UNSIGNED NULL COMMENT '상위 분류 ID(최상위는 NULL)',
    category_nm VARCHAR(100) NOT NULL COMMENT '분류명',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '같은 상위 안의 정렬 순서',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(Y/N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_category PRIMARY KEY (category_id),
    CONSTRAINT uk_tb_category_code UNIQUE (sys_id, category_code),
    CONSTRAINT fk_tb_category_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_category_parent FOREIGN KEY (parent_category_id) REFERENCES tb_category (category_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_batch_job (
    job_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '배치 작업 ID(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 ID',
    job_name VARCHAR(50) NOT NULL COMMENT '작업명(업무 키)',
    cron_expr VARCHAR(50) NULL COMMENT '실행 주기(Spring 6칸 크론식, NULL 이면 수동 전용. 과거 5칸 값은 조회 시 초 0 을 붙여 해석)',
    job_desc VARCHAR(200) NULL COMMENT '작업 설명',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(Y/N)',
    last_run_at DATETIME(3) NULL COMMENT '최근 실행 일시(실행기가 기록)',
    last_result_code VARCHAR(20) NOT NULL DEFAULT 'NONE' COMMENT '최근 실행 결과(SUCCESS/FAIL/NONE)',
    run_requested_at DATETIME(3) NULL COMMENT '수동 실행 요청 일시(실행기가 처리 후 비움)',
    job_nm VARCHAR(150) NULL COMMENT '작업 표시명(NULL 이면 작업명 표시)',
    biz_group_code VARCHAR(30) NOT NULL DEFAULT 'ETC' COMMENT '업무구분 코드(BATCH_BIZ_GRP, 기본 ETC)',
    manual_run_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '수동 실행 허용 여부(Y/N)',
    param_schema_json VARCHAR(1000) NULL COMMENT '허용 실행 파라미터 정의(JSON 배열 name/type/required)',
    version INT NOT NULL DEFAULT 0 COMMENT '낙관적 잠금 버전(수정 시 1 증가)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_batch_job PRIMARY KEY (job_id),
    CONSTRAINT uk_tb_batch_job_name UNIQUE (sys_id, job_name),
    CONSTRAINT ck_batch_job_manual_yn CHECK (manual_run_yn IN ('Y', 'N')),
    CONSTRAINT fk_tb_batch_job_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_user_transfer (
    transfer_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '발령 ID(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '대상 사용자 ID',
    transfer_type_code VARCHAR(20) NOT NULL COMMENT '발령 구분(TRANSFER/CONCURRENT/DISPATCH)',
    effective_date DATE NOT NULL COMMENT '시행일',
    from_dept_id BIGINT UNSIGNED NULL COMMENT '이전 부서 ID',
    to_dept_id BIGINT UNSIGNED NULL COMMENT '이동 부서 ID',
    from_pos_nm VARCHAR(50) NULL COMMENT '이전 직급명 스냅샷',
    to_pos_nm VARCHAR(50) NULL COMMENT '이동 후 직급명 스냅샷',
    transfer_status_code VARCHAR(20) NOT NULL DEFAULT 'DONE' COMMENT '발령 상태(PLANNED 적용대기/DONE 적용완료/CANCELED 취소/FAILED 적용실패)',
    appt_no VARCHAR(20) NULL COMMENT '발령번호(A+yyMM-순번, 인사발령 화면 등록 건만)',
    from_position_code VARCHAR(20) NULL COMMENT '변경 전 직급 코드(적용 시점 값)',
    to_position_code VARCHAR(20) NULL COMMENT '변경 후 직급 코드',
    from_duty_code VARCHAR(20) NULL COMMENT '변경 전 직책 코드(적용 시점 값)',
    to_duty_code VARCHAR(20) NULL COMMENT '변경 후 직책 코드',
    main_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '원소속 여부(Y 원소속/N 겸직)',
    conc_end_date DATE NULL COMMENT '겸직 종료 예정일(겸직 발령만)',
    after_user_status VARCHAR(20) NULL COMMENT '변경 후 재직 상태(휴직 ON_LEAVE/복직 ACTIVE/퇴사 RETIRED)',
    conc_id BIGINT UNSIGNED NULL COMMENT '반영된 겸직 ID(tb_user_concurrent_post, 겸직·겸직해제 적용 결과)',
    src_type_code VARCHAR(20) NOT NULL DEFAULT 'LOCAL' COMMENT '원천(HR 인사DB 연계/LOCAL 수기)',
    source_appointment_id VARCHAR(128) NULL COMMENT '인사 원천 발령 ID(HR 중복 수신 방지)',
    source_version VARCHAR(50) NULL COMMENT '인사 원천 버전(오래된 이벤트 무시)',
    doc_no VARCHAR(50) NULL COMMENT '근거번호(인사명령서 번호)',
    reason VARCHAR(500) NULL COMMENT '발령 사유',
    cancel_reason VARCHAR(500) NULL COMMENT '취소 사유',
    fail_reason VARCHAR(500) NULL COMMENT '적용 실패 사유(배치·즉시적용 실패 시)',
    applied_at DATETIME(3) NULL COMMENT '적용 일시',
    applied_by VARCHAR(50) NULL COMMENT '적용자 ID(배치는 SYSTEM)',
    version INT NOT NULL DEFAULT 0 COMMENT '낙관적 잠금 버전',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_user_transfer PRIMARY KEY (transfer_id),
    CONSTRAINT uk_tb_user_transfer_no UNIQUE (appt_no),
    CONSTRAINT uk_tb_user_transfer_source UNIQUE (src_type_code, source_appointment_id),
    KEY ix_tb_user_transfer_user (user_id, effective_date),
    KEY ix_tb_user_transfer_status (transfer_status_code, effective_date),
    CONSTRAINT ck_tb_user_transfer_main_yn CHECK (main_yn IN ('Y', 'N')),
    CONSTRAINT ck_tb_user_transfer_status CHECK (transfer_status_code IN ('PLANNED', 'DONE', 'CANCELED', 'FAILED')),
    CONSTRAINT fk_tb_user_transfer_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_master_change_his (
    change_his_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '기준정보 변경 이력 ID(PK)',
    target_code VARCHAR(20) NOT NULL COMMENT '대상 구분(CODE/POSITION/ORG 기준정보, USER 사용자, DEPT 조직 개편)',
    target_key VARCHAR(100) NOT NULL COMMENT '대상 키(예: 코드그룹.코드값, USER 는 로그인 ID, DEPT 는 부서 코드 스냅샷)',
    target_nm VARCHAR(100) NULL COMMENT '대상 이름 스냅샷(DEPT 는 부서명)',
    ref_id BIGINT UNSIGNED NULL COMMENT '대상 행 PK(복원 시 사용, USER 는 사용자 ID, DEPT 는 부서 ID)',
    action_code VARCHAR(20) NOT NULL COMMENT '변경 유형(CODE 계열 CREATE/UPDATE/DELETE, USER REGISTER/MODIFY/LOCK/UNLOCK, DEPT CREATE/RENAME/MOVE/CLOSE)',
    before_val VARCHAR(500) NULL COMMENT '변경 전 값(복원할 값)',
    after_val VARCHAR(500) NULL COMMENT '변경 후 값(USER 는 변경 내용 요약, 개인정보 값 제외)',
    change_reason VARCHAR(500) NULL COMMENT '변경 사유(DEPT)',
    connect_ip VARCHAR(45) NULL COMMENT '처리 요청 IP(USER)',
    restored_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '복원 처리 여부(Y/N)',
    restored_at DATETIME(3) NULL COMMENT '복원 일시',
    restored_by VARCHAR(50) NULL COMMENT '복원자 ID',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '기록 일시',
    created_by VARCHAR(50) NULL COMMENT '기록 주체 ID',
    CONSTRAINT pk_tb_master_change_his PRIMARY KEY (change_his_id),
    KEY ix_tb_master_change_target (target_code, ref_id, created_at),
    KEY ix_tb_master_change_his_target (target_code, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_ops_check (
    check_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '점검 항목 ID(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 ID',
    check_code VARCHAR(50) NOT NULL COMMENT '점검 코드(업무 키)',
    check_nm VARCHAR(100) NOT NULL COMMENT '점검명',
    check_type_code VARCHAR(20) NOT NULL COMMENT '구분(BACKUP/INTEGRITY)',
    schedule_desc VARCHAR(100) NULL COMMENT '실행 주기 설명',
    last_run_at DATETIME(3) NULL COMMENT '최근 실행 일시',
    last_result_code VARCHAR(20) NOT NULL DEFAULT 'NONE' COMMENT '최근 결과(OK/WARN/NG/NONE)',
    last_detail VARCHAR(500) NULL COMMENT '최근 결과 상세',
    run_requested_at DATETIME(3) NULL COMMENT '실행 요청 일시(백업 실행기가 처리 후 비움)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(Y/N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_ops_check PRIMARY KEY (check_id),
    CONSTRAINT uk_tb_ops_check_code UNIQUE (sys_id, check_code),
    CONSTRAINT fk_tb_ops_check_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_notice (
    notice_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '공지 ID(PK)',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 ID',
    category_nm VARCHAR(30) NOT NULL COMMENT '공지 분류(전체 공지/시스템/인사/보안 등)',
    notice_title VARCHAR(100) NOT NULL COMMENT '공지 제목',
    notice_cntnt TEXT NOT NULL COMMENT '공지 본문(텍스트)',
    pin_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '상단 고정 여부(Y/N)',
    notice_status_code VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED' COMMENT '게시 상태(DRAFT/PUBLISHED/HIDDEN/DELETED)',
    view_cnt INT NOT NULL DEFAULT 0 COMMENT '조회수',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    scope_code VARCHAR(15) NOT NULL DEFAULT 'ALL' COMMENT '공지 범위(ALL 전사, DEPT 부서 공지)',
    target_dept_id BIGINT UNSIGNED NULL COMMENT '부서 공지 대상 부서 ID(tb_dept, scope_code=DEPT 일 때 필수)',
    urgent_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '긴급·중요 배지 여부(Y/N)',
    post_start_date DATE NULL COMMENT '게시 시작일(NULL 이면 즉시)',
    post_end_date DATE NULL COMMENT '게시 종료일(NULL 이면 계속)',
    file_grp_id BIGINT UNSIGNED NULL COMMENT '첨부파일 그룹 ID(tb_file_grp)',
    publish_from DATETIME(3) NULL COMMENT '게시 시작 일시(KST, NULL 이면 임시저장)',
    publish_to DATETIME(3) NULL COMMENT '게시 종료 일시(KST, NULL 이면 무기한)',
    pin_ordr INT NULL COMMENT '상단 고정 순서(1~5)',
    pin_to DATETIME(3) NULL COMMENT '상단 고정 종료 일시(NULL 이면 게시 종료까지)',
    notify_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '게시 시 웹 알림 발송 요청 여부(Y/N)',
    notified_at DATETIME(3) NULL COMMENT '웹 알림 발송 일시(중복 발송 방지)',
    prev_status_code VARCHAR(20) NULL COMMENT '숨김·삭제 직전 상태(복구용)',
    mod_reason VARCHAR(500) NULL COMMENT '최근 조치 사유',
    post_dept_id BIGINT UNSIGNED NULL COMMENT '게시부서 ID(tb_dept)',
    CONSTRAINT pk_tb_notice PRIMARY KEY (notice_id),
    KEY ix_tb_notice_list (sys_id, notice_status_code, pin_yn, created_at),
    KEY ix_notice_scope (scope_code, target_dept_id, post_start_date, post_end_date),
    CONSTRAINT ck_notice_scope CHECK (scope_code IN ('ALL', 'DEPT') AND (scope_code = 'ALL' OR target_dept_id IS NOT NULL)),
    CONSTRAINT ck_notice_urgent CHECK (urgent_yn IN ('Y', 'N')),
    CONSTRAINT ck_notice_period CHECK (post_start_date IS NULL OR post_end_date IS NULL OR post_start_date <= post_end_date),
    CONSTRAINT fk_tb_notice_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_notice_dept FOREIGN KEY (target_dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_notice_file FOREIGN KEY (file_grp_id) REFERENCES tb_file_grp (file_grp_id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_notice_post_dept FOREIGN KEY (post_dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_notice_target (
    notice_id BIGINT UNSIGNED NOT NULL COMMENT '공지 ID(PK, tb_notice)',
    dept_id BIGINT UNSIGNED NOT NULL COMMENT '대상 부서 ID(PK, tb_dept)',
    include_sub_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '하위 부서 포함(Y/N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    CONSTRAINT pk_tb_notice_target PRIMARY KEY (notice_id, dept_id),
    CONSTRAINT ck_notice_target_yn CHECK (include_sub_yn IN ('Y', 'N')),
    CONSTRAINT fk_notice_target_notice FOREIGN KEY (notice_id) REFERENCES tb_notice (notice_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_notice_target_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='공지 공개 대상 부서(부서 공지 다중 대상)';

CREATE TABLE IF NOT EXISTS tb_notice_read (
    notice_id BIGINT UNSIGNED NOT NULL COMMENT '공지 ID(PK, tb_notice)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '열람 사용자 ID(PK, tb_user)',
    first_read_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '첫 열람 일시',
    last_read_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '마지막 열람 일시',
    read_cnt INT NOT NULL DEFAULT 1 COMMENT '열람 횟수',
    CONSTRAINT pk_tb_notice_read PRIMARY KEY (notice_id, user_id),
    CONSTRAINT fk_notice_read_notice FOREIGN KEY (notice_id) REFERENCES tb_notice (notice_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_notice_read_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='공지 열람 기록(사용자별 1행)';

CREATE TABLE IF NOT EXISTS tb_aprv_doc (
    aprv_doc_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '결재 문서 ID(PK)',
    aprv_type_code VARCHAR(20) NOT NULL COMMENT '결재 유형(AUTH/WORK/ETC)',
    resource_type VARCHAR(50) NULL COMMENT '연결 업무 리소스 유형',
    resource_id VARCHAR(100) NULL COMMENT '연결 업무 리소스 식별자',
    title VARCHAR(100) NOT NULL COMMENT '문서 제목',
    content TEXT NOT NULL COMMENT '문서 본문(HTML/JSON/텍스트)',
    urgent_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '긴급 여부(Y/N)',
    status_code VARCHAR(20) NOT NULL COMMENT '상태(DRAFT 임시, PROGRESS 진행, APPROVED 승인, REJECTED 반려, CANCEL 회수)',
    drafter_id BIGINT UNSIGNED NOT NULL COMMENT '기안자 사용자 ID',
    version BIGINT NOT NULL DEFAULT 0 COMMENT '낙관적 잠금 버전',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '최종 변경자 ID',
    form_id BIGINT UNSIGNED NULL COMMENT '결재 양식 ID(tb_aprv_form, 양식 없이 기안하면 NULL)',
    doc_no VARCHAR(40) NULL COMMENT '공식 문서번호(최종 승인 시 자동 채번)',
    draft_dept_id BIGINT UNSIGNED NULL COMMENT '기안 부서 ID(tb_dept, 겸직 부서 반영)',
    file_grp_id BIGINT UNSIGNED NULL COMMENT '첨부파일 그룹 ID(tb_file_grp)',
    draft_dt DATETIME(3) NULL COMMENT '상신 일시',
    comp_dt DATETIME(3) NULL COMMENT '최종 승인/반려 일시',
    form_data_json TEXT NULL COMMENT '연동 업무 데이터 JSON(휴가일수·금액 등)',
    curr_step_no SMALLINT NOT NULL DEFAULT 0 COMMENT '현재 결재 대기 순번(step_no, 완료 문서는 마지막 처리 순번)',
    tot_step_cnt SMALLINT NOT NULL DEFAULT 0 COMMENT '전체 결재 단계 수(참조 제외 마지막 step_no)',
    CONSTRAINT pk_tb_aprv_doc PRIMARY KEY (aprv_doc_id),
    CONSTRAINT uk_aprv_doc_no UNIQUE (doc_no),
    KEY ix_tb_aprv_doc_drafter (drafter_id, status_code, created_at),
    KEY ix_tb_aprv_doc_resource (resource_type, resource_id),
    CONSTRAINT ck_tb_aprv_doc_urgent CHECK (urgent_yn IN ('Y', 'N')),
    CONSTRAINT ck_tb_aprv_doc_status CHECK (status_code IN ('DRAFT', 'PROGRESS', 'APPROVED', 'REJECTED', 'CANCEL')),
    CONSTRAINT fk_tb_aprv_doc_drafter FOREIGN KEY (drafter_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_aprv_doc_form FOREIGN KEY (form_id) REFERENCES tb_aprv_form (aprv_form_id),
    CONSTRAINT fk_aprv_doc_dept FOREIGN KEY (draft_dept_id) REFERENCES tb_dept (dept_id) ON DELETE SET NULL ON UPDATE RESTRICT,
    CONSTRAINT fk_aprv_doc_file FOREIGN KEY (file_grp_id) REFERENCES tb_file_grp (file_grp_id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_aprv_line (
    aprv_line_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '결재선 ID(PK)',
    aprv_doc_id BIGINT UNSIGNED NOT NULL COMMENT '결재 문서 ID',
    approver_id BIGINT UNSIGNED NOT NULL COMMENT '결재자 사용자 ID',
    step_no SMALLINT NOT NULL COMMENT '결재 순서',
    decision_code VARCHAR(20) NULL COMMENT '결재 결과(APPROVE/REJECT)',
    decision_comment VARCHAR(500) NULL COMMENT '결재 의견',
    decided_at DATETIME(3) NULL COMMENT '결재 처리 일시',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '최초 생성자 ID',
    appr_stat_code VARCHAR(15) NOT NULL DEFAULT 'READY' COMMENT '처리 상태(READY 예정, WAIT 대기, APPR 승인, REJ 반려, SKIP 전결생략)',
    proxy_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '대결 처리 여부(Y/N, Y 이면 act_user_id 가 대결자)',
    delegate_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '전결 처리 여부(Y/N)',
    read_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '열람 여부(Y/N, 참조함 관리)',
    appr_type_code VARCHAR(15) NOT NULL DEFAULT 'APPR' COMMENT '유형(DRAFT 기안, REVIEW 검토, AGREE 합의, APPR 결재, CC 참조)',
    act_user_id BIGINT UNSIGNED NULL COMMENT '실제 처리자 ID(대결 시 대결자, tb_user)',
    appr_dept_nm VARCHAR(100) NULL COMMENT '기안 시점 부서명 스냅샷',
    appr_pos_nm VARCHAR(50) NULL COMMENT '기안 시점 직책명 스냅샷',
    CONSTRAINT pk_tb_aprv_line PRIMARY KEY (aprv_line_id),
    CONSTRAINT uk_tb_aprv_line_step UNIQUE (aprv_doc_id, step_no),
    CONSTRAINT uk_tb_aprv_line_user UNIQUE (aprv_doc_id, approver_id),
    KEY ix_tb_aprv_line_waiting (approver_id, decision_code, aprv_doc_id, step_no),
    CONSTRAINT ck_tb_aprv_line_decision CHECK (decision_code IS NULL OR decision_code IN ('APPROVE', 'REJECT')),
    CONSTRAINT ck_aprv_line_stat CHECK (appr_stat_code IN ('READY','WAIT','APPR','REJ','SKIP')),
    CONSTRAINT ck_aprv_line_yn CHECK (proxy_yn IN ('Y','N') AND delegate_yn IN ('Y','N') AND read_yn IN ('Y','N')),
    CONSTRAINT ck_aprv_line_type CHECK (appr_type_code IN ('DRAFT','REVIEW','AGREE','APPR','CC')),
    CONSTRAINT fk_tb_aprv_line_doc FOREIGN KEY (aprv_doc_id) REFERENCES tb_aprv_doc (aprv_doc_id) ON DELETE CASCADE ON UPDATE RESTRICT,
    CONSTRAINT fk_tb_aprv_line_user FOREIGN KEY (approver_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_aprv_line_act FOREIGN KEY (act_user_id) REFERENCES tb_user (user_id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_user_leave (
    leave_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '휴직·퇴사 신청 ID(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '대상 사원 ID',
    leave_type_code VARCHAR(20) NOT NULL COMMENT '신청 구분(LEAVE 휴직/RETURN 복직/RESIGN 퇴사)',
    reason_code VARCHAR(30) NULL COMMENT '사유 코드(휴직 사유·퇴사 사유)',
    reason_dtl VARCHAR(500) NULL COMMENT '사유 상세',
    start_date DATE NOT NULL COMMENT '시작일(휴직 시작일/복직일/퇴사일)',
    end_date DATE NULL COMMENT '종료 예정일(휴직만)',
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' COMMENT '처리 상태(REQUESTED/APPROVED/REJECTED/CANCELED)',
    decided_at DATETIME(3) NULL COMMENT '승인·반려·취소 처리 일시',
    decided_by VARCHAR(50) NULL COMMENT '처리자 ID',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_user_leave PRIMARY KEY (leave_id),
    KEY ix_tb_user_leave_user (user_id, start_date),
    KEY ix_tb_user_leave_status (status_code, created_at),
    CONSTRAINT ck_tb_user_leave_type CHECK (leave_type_code IN ('LEAVE', 'RETURN', 'RESIGN')),
    CONSTRAINT ck_tb_user_leave_status CHECK (status_code IN ('REQUESTED', 'APPROVED', 'REJECTED', 'CANCELED')),
    CONSTRAINT fk_tb_user_leave_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_doc_document (
    doc_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    owner_id BIGINT UNSIGNED NOT NULL,
    original_name VARCHAR(100) NOT NULL,
    storage_key VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    scope_code VARCHAR(10) NOT NULL DEFAULT 'MY' COMMENT '문서 범위(MY 내 문서, DEPT 부서 문서, SHARE 공유 문서)',
    dept_id BIGINT UNSIGNED NULL COMMENT '부서 문서의 소속 부서 ID(tb_dept)',
    file_grp_id BIGINT UNSIGNED NULL COMMENT '공통 파일 그룹 ID(tb_file_grp, 1:1 연결 시)',
    folder_path VARCHAR(200) NULL COMMENT '폴더 경로(예: /02.WCPS 구축산출물/화면정의서, NULL 이면 최상위)',
    tag_txt VARCHAR(300) NULL COMMENT '검색 해시태그(예: #ERD,#DB설계)',
    sec_grade_code VARCHAR(15) NOT NULL DEFAULT 'NORMAL' COMMENT '보안 등급(NORMAL 일반, CONFIDENTIAL 부서 대외비)',
    share_json TEXT NULL COMMENT '부서 단위 공유 대상·권한 JSON(개인 공유는 tb_doc_share)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(삭제 시 N 논리 삭제)',
    CONSTRAINT pk_doc_document PRIMARY KEY (doc_id),
    CONSTRAINT uk_doc_owner_name UNIQUE (owner_id, original_name),
    CONSTRAINT uk_doc_storage_key UNIQUE (storage_key),
    KEY ix_doc_document_dept (dept_id, scope_code, use_yn),
    CONSTRAINT ck_doc_size CHECK (file_size > 0 AND file_size <= 10485760),
    CONSTRAINT ck_doc_document_scope CHECK (scope_code IN ('MY','DEPT','SHARE')),
    CONSTRAINT ck_doc_document_grade CHECK (sec_grade_code IN ('NORMAL', 'CONFIDENTIAL')),
    CONSTRAINT ck_doc_document_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT fk_doc_owner FOREIGN KEY (owner_id) REFERENCES tb_user (user_id),
    CONSTRAINT fk_doc_document_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id),
    CONSTRAINT fk_doc_document_file_grp FOREIGN KEY (file_grp_id) REFERENCES tb_file_grp (file_grp_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_doc_share (
    doc_id BIGINT UNSIGNED NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    permission_code VARCHAR(4) NOT NULL,
    expires_on DATE NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_doc_share PRIMARY KEY (doc_id, user_id),
    KEY ix_doc_share_user (user_id, expires_on),
    CONSTRAINT ck_doc_share_permission CHECK (permission_code IN ('READ','EDIT','DOWNLOAD')),
    CONSTRAINT fk_doc_share_doc FOREIGN KEY (doc_id) REFERENCES tb_doc_document (doc_id) ON DELETE CASCADE,
    CONSTRAINT fk_doc_share_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_attendance (
    attendance_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '근태 ID(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '사용자 ID',
    work_date DATE NOT NULL COMMENT '근무일',
    check_in_at DATETIME(3) NOT NULL COMMENT '출근 일시',
    check_out_at DATETIME(3) NULL COMMENT '퇴근 일시',
    status_code VARCHAR(20) NOT NULL DEFAULT 'NORMAL' COMMENT '상태(NORMAL 정상/LATE 지각/EARLY_LEAVE 조퇴/OVERTIME 연장/OUTSIDE 외근)',
    base_min INT NOT NULL DEFAULT 0 COMMENT '기본 인정 근무시간(분, 점심 휴게 공제 후)',
    ext_min INT NOT NULL DEFAULT 0 COMMENT '연장·휴일 인정 근무시간(분, 승인된 연장근무 반영)',
    remark VARCHAR(200) NULL COMMENT '근태 비고·외근지 요약',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    in_ip VARCHAR(45) NULL COMMENT '출근 접속 IP(사내망 출퇴근 증적)',
    out_ip VARCHAR(45) NULL COMMENT '퇴근 접속 IP',
    CONSTRAINT pk_tb_attendance PRIMARY KEY (attendance_id),
    CONSTRAINT uk_attendance_user_date UNIQUE (user_id, work_date),
    CONSTRAINT ck_attendance_status CHECK (status_code IN ('NORMAL', 'LATE', 'EARLY_LEAVE', 'OVERTIME', 'OUTSIDE')),
    CONSTRAINT fk_attendance_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_leave_balance (
    balance_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '연차 잔여 ID(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '사용자 ID',
    leave_year SMALLINT NOT NULL COMMENT '대상 연도',
    total_days DECIMAL(4,1) NOT NULL COMMENT '부여 일수',
    used_days DECIMAL(4,1) NOT NULL DEFAULT 0 COMMENT '사용(승인) 일수',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_leave_balance PRIMARY KEY (balance_id),
    CONSTRAINT uk_leave_balance_user_year UNIQUE (user_id, leave_year),
    CONSTRAINT ck_leave_balance_days CHECK (total_days >= 0 AND used_days >= 0 AND used_days <= total_days),
    CONSTRAINT fk_leave_balance_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_leave_request (
    leave_req_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '휴가 신청 ID(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '신청자 사용자 ID',
    rec_type_code VARCHAR(15) NOT NULL DEFAULT 'LEAVE' COMMENT '레코드 구분(LEAVE 휴가, OVERTIME 연장·휴일근무, OUTSIDE 외근)',
    leave_type_code VARCHAR(20) NOT NULL COMMENT '세부유형(ANNUAL/HALF_AM/HALF_PM, 연장 OT_WEEK 평일·OT_HOLI 휴일, 외근 OUT_DAY)',
    start_date DATE NOT NULL COMMENT '시작일',
    end_date DATE NOT NULL COMMENT '종료일',
    start_hm CHAR(4) NULL COMMENT '시작 시각(HHMM, 연장·외근)',
    end_hm CHAR(4) NULL COMMENT '종료 시각(HHMM, 연장·외근)',
    leave_days DECIMAL(4,1) NOT NULL COMMENT '차감 일수(주말·공휴일 제외, 반차 0.5, 연장·외근은 0)',
    req_qty DECIMAL(5,1) NULL COMMENT '신청량(연장·외근 시간)',
    place_txt VARCHAR(200) NULL COMMENT '외근지 및 방문 목적(외근 필수)',
    aprv_doc_id BIGINT UNSIGNED NULL COMMENT '연계 전자결재 문서 ID(tb_aprv_doc)',
    reason VARCHAR(500) NULL COMMENT '사유',
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' COMMENT '상태(REQUESTED/APPROVED/REJECTED/CANCELED)',
    decided_by VARCHAR(50) NULL COMMENT '처리자 로그인 ID',
    decided_at DATETIME(3) NULL COMMENT '처리 일시',
    decision_comment VARCHAR(500) NULL COMMENT '처리 의견(반려 사유)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_leave_request PRIMARY KEY (leave_req_id),
    KEY ix_leave_request_user (user_id, start_date),
    KEY ix_leave_request_status (status_code, created_at),
    CONSTRAINT ck_leave_request_type CHECK (leave_type_code IN ('ANNUAL', 'HALF_AM', 'HALF_PM', 'OT_WEEK', 'OT_HOLI', 'OUT_DAY')),
    CONSTRAINT ck_leave_request_rec CHECK (rec_type_code IN ('LEAVE', 'OVERTIME', 'OUTSIDE')),
    CONSTRAINT ck_leave_request_status CHECK (status_code IN ('REQUESTED', 'APPROVED', 'REJECTED', 'CANCELED')),
    CONSTRAINT ck_leave_request_period CHECK (start_date <= end_date AND leave_days >= 0 AND (rec_type_code <> 'LEAVE' OR leave_days > 0)),
    CONSTRAINT fk_leave_request_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT fk_leave_request_aprv FOREIGN KEY (aprv_doc_id) REFERENCES tb_aprv_doc (aprv_doc_id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_std_domain (
    domain_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '표준 도메인 ID(PK)',
    domain_name VARCHAR(100) NOT NULL COMMENT '도메인명(예: 사용자명)',
    data_type VARCHAR(30) NOT NULL COMMENT '데이터 타입(VARCHAR/CHAR/INT/BIGINT/DECIMAL/DATE/DATETIME)',
    data_length INT NULL COMMENT '길이(문자·숫자 정밀도)',
    decimal_len INT NULL COMMENT '소수 자릿수',
    description VARCHAR(500) NULL COMMENT '설명',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    dom_grp_code VARCHAR(20) NULL COMMENT '표준 도메인 그룹(명칭, 코드, 일자 등)',
    CONSTRAINT pk_tb_std_domain PRIMARY KEY (domain_id),
    CONSTRAINT uk_std_domain_name UNIQUE (domain_name),
    CONSTRAINT ck_std_domain_use CHECK (use_yn IN ('Y', 'N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_std_word (
    word_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '표준 단어 ID(PK)',
    word_name VARCHAR(50) NOT NULL COMMENT '단어(한글)',
    word_eng VARCHAR(100) NOT NULL COMMENT '영문명',
    abbr VARCHAR(30) NOT NULL COMMENT '영문 약어(컬럼명 조합에 사용)',
    description VARCHAR(500) NULL COMMENT '설명',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_std_word PRIMARY KEY (word_id),
    CONSTRAINT uk_std_word_name UNIQUE (word_name),
    CONSTRAINT uk_std_word_abbr UNIQUE (abbr),
    CONSTRAINT ck_std_word_use CHECK (use_yn IN ('Y', 'N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_std_term (
    term_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '표준 용어 ID(PK)',
    term_name VARCHAR(100) NOT NULL COMMENT '용어(한글, 예: 사용자명)',
    term_eng VARCHAR(100) NOT NULL COMMENT '컬럼명(영문 소문자·밑줄, 예: user_nm)',
    domain_id BIGINT UNSIGNED NOT NULL COMMENT '표준 도메인 ID',
    description VARCHAR(500) NULL COMMENT '업무 정의',
    usage_note VARCHAR(500) NULL COMMENT '사용처 메모',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_std_term PRIMARY KEY (term_id),
    CONSTRAINT uk_std_term_name UNIQUE (term_name),
    CONSTRAINT uk_std_term_eng UNIQUE (term_eng),
    CONSTRAINT ck_std_term_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT fk_std_term_domain FOREIGN KEY (domain_id) REFERENCES tb_std_domain (domain_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_std_term_word (
    term_id BIGINT UNSIGNED NOT NULL COMMENT '표준 용어 ID',
    word_id BIGINT UNSIGNED NOT NULL COMMENT '표준 단어 ID',
    word_seq INT NOT NULL COMMENT '용어 내 단어 순서',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    CONSTRAINT pk_std_term_word PRIMARY KEY (term_id, word_id),
    CONSTRAINT uk_std_term_word_seq UNIQUE (term_id, word_seq),
    CONSTRAINT ck_std_term_word_seq CHECK (word_seq > 0),
    CONSTRAINT fk_std_term_word_term FOREIGN KEY (term_id) REFERENCES tb_std_term (term_id),
    CONSTRAINT fk_std_term_word_word FOREIGN KEY (word_id) REFERENCES tb_std_word (word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_std_request (
    req_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '표준 신청 ID(PK)',
    requester_id BIGINT UNSIGNED NOT NULL COMMENT '신청자 사용자 ID',
    req_type_code VARCHAR(10) NOT NULL COMMENT '신청 유형(TERM/DOMAIN)',
    req_name VARCHAR(100) NOT NULL COMMENT '신청 용어명 또는 도메인명',
    req_eng VARCHAR(100) NULL COMMENT '신청 컬럼명(TERM 일 때)',
    domain_id BIGINT UNSIGNED NULL COMMENT '기존 도메인 ID(TERM 이 기존 도메인을 쓸 때)',
    data_type VARCHAR(30) NULL COMMENT '데이터 타입(DOMAIN 일 때)',
    data_length INT NULL COMMENT '길이(DOMAIN 일 때)',
    decimal_len INT NULL COMMENT '소수 자릿수(DOMAIN 일 때)',
    description VARCHAR(500) NOT NULL COMMENT '업무 정의(신청자·업무 담당자가 입력)',
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' COMMENT '상태(REQUESTED/SUPPLEMENT/APPROVED/REJECTED)',
    review_comment VARCHAR(500) NULL COMMENT '검토 의견(보완 요청·반려 사유)',
    reviewed_by VARCHAR(50) NULL COMMENT '검토자 로그인 ID',
    reviewed_at DATETIME(3) NULL COMMENT '검토 일시',
    applied_term_id BIGINT UNSIGNED NULL COMMENT '승인되어 등록된 표준 용어 ID',
    assignee_id BIGINT UNSIGNED NULL COMMENT '지정된 업무 담당자 사용자 ID(NULL=데이터 표준 담당자 누구나)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_std_request PRIMARY KEY (req_id),
    KEY ix_std_request_requester (requester_id, status_code),
    KEY ix_std_request_status (status_code, created_at),
    KEY ix_std_request_assignee (assignee_id, status_code),
    CONSTRAINT ck_std_request_type CHECK (req_type_code IN ('TERM', 'DOMAIN')),
    CONSTRAINT ck_std_request_status CHECK (status_code IN ('REQUESTED', 'SUPPLEMENT', 'APPROVED', 'REJECTED')),
    CONSTRAINT fk_std_request_user FOREIGN KEY (requester_id) REFERENCES tb_user (user_id),
    CONSTRAINT fk_std_request_assignee FOREIGN KEY (assignee_id) REFERENCES tb_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_dev_doc (
    doc_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '개발 문서 ID(PK)',
    doc_type_code VARCHAR(10) NOT NULL COMMENT '문서 유형(FUNC 기능·화면/IF 인터페이스/UI_KIT 공통 예제/GUIDE 가이드)',
    doc_code VARCHAR(50) NOT NULL COMMENT '문서 코드(기능 ID·화면 ID·인터페이스 ID 등)',
    title VARCHAR(200) NOT NULL COMMENT '제목',
    summary VARCHAR(500) NULL COMMENT '요약',
    content VARCHAR(4000) NULL COMMENT '본문(일반 텍스트)',
    screen_code VARCHAR(50) NULL COMMENT '관련 화면 코드',
    api_path VARCHAR(200) NULL COMMENT '관련 API 경로',
    source_path VARCHAR(300) NULL COMMENT '소스 위치(저장소 상대 경로)',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '정렬 순서',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_dev_doc PRIMARY KEY (doc_id),
    CONSTRAINT uk_dev_doc_type_code UNIQUE (doc_type_code, doc_code),
    CONSTRAINT ck_dev_doc_type CHECK (doc_type_code IN ('FUNC', 'IF', 'UI_KIT', 'GUIDE')),
    CONSTRAINT ck_dev_doc_use CHECK (use_yn IN ('Y', 'N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_dev_task (
    task_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '개발 할 일 ID(PK)',
    assignee_id BIGINT UNSIGNED NOT NULL COMMENT '담당 사용자 ID',
    task_type_code VARCHAR(20) NOT NULL COMMENT '유형(TASK 작업/DEFECT 결함/PR_REVIEW PR 검토/STD_SUPPLEMENT 표준 신청 보완)',
    title VARCHAR(200) NOT NULL COMMENT '제목',
    status_code VARCHAR(20) NOT NULL DEFAULT 'TODO' COMMENT '상태(TODO/IN_PROGRESS/DONE)',
    due_date DATE NULL COMMENT '기한',
    ref_note VARCHAR(300) NULL COMMENT '참조(PR 번호·결함 번호·표준 신청 ID 등)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    menu_id BIGINT UNSIGNED NULL COMMENT '관련 화면(메뉴) ID(tb_menu)',
    CONSTRAINT pk_tb_dev_task PRIMARY KEY (task_id),
    KEY ix_dev_task_assignee (assignee_id, status_code, due_date),
    CONSTRAINT ck_dev_task_type CHECK (task_type_code IN ('TASK', 'DEFECT', 'PR_REVIEW', 'STD_SUPPLEMENT')),
    CONSTRAINT ck_dev_task_status CHECK (status_code IN ('TODO', 'IN_PROGRESS', 'DONE')),
    CONSTRAINT fk_dev_task_user FOREIGN KEY (assignee_id) REFERENCES tb_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_dev_milestone (
    ms_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '개발 일정 ID(PK)',
    project_name VARCHAR(100) NOT NULL COMMENT '프로젝트명',
    ms_type_code VARCHAR(20) NOT NULL COMMENT '유형(DEV_DONE 개발 완료/INTEGRATION_TEST 통합테스트/REVIEW 검수/DEPLOY 배포)',
    title VARCHAR(200) NOT NULL COMMENT '제목',
    ms_date DATE NOT NULL COMMENT '일정일',
    status_code VARCHAR(20) NOT NULL DEFAULT 'PLANNED' COMMENT '상태(PLANNED/DONE)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    start_date DATE NULL COMMENT '시작일(ms_date 는 종료·기준일)',
    end_date DATE NULL COMMENT '종료일',
    ms_desc VARCHAR(500) NULL COMMENT '마일스톤 설명',
    CONSTRAINT pk_tb_dev_milestone PRIMARY KEY (ms_id),
    KEY ix_dev_milestone_date (ms_date),
    CONSTRAINT ck_dev_ms_type CHECK (ms_type_code IN ('DEV_DONE', 'INTEGRATION_TEST', 'REVIEW', 'DEPLOY')),
    CONSTRAINT ck_dev_ms_status CHECK (status_code IN ('PLANNED', 'DONE'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_dev_build (
    build_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '빌드 이력 ID(PK)',
    project_name VARCHAR(100) NOT NULL COMMENT '프로젝트명',
    build_no VARCHAR(30) NOT NULL COMMENT '빌드 번호',
    status_code VARCHAR(20) NOT NULL COMMENT '상태(SUCCESS/FAILED/RUNNING)',
    finished_at DATETIME(3) NULL COMMENT '종료 일시',
    detail VARCHAR(300) NULL COMMENT '요약(실패 원인 등)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    env_code VARCHAR(10) NOT NULL DEFAULT 'DEV' COMMENT '환경(DEV, STG)',
    branch_nm VARCHAR(100) NULL COMMENT '브랜치명',
    commit_sha VARCHAR(64) NULL COMMENT '커밋 SHA',
    CONSTRAINT pk_tb_dev_build PRIMARY KEY (build_id),
    KEY ix_dev_build_project (project_name, build_id),
    CONSTRAINT ck_dev_build_status CHECK (status_code IN ('SUCCESS', 'FAILED', 'RUNNING')),
    CONSTRAINT ck_dev_build_env CHECK (env_code IN ('DEV','STG'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_user_concurrent_post (
    conc_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '겸직 ID(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '사용자 ID',
    dept_id BIGINT UNSIGNED NOT NULL COMMENT '겸직 부서 ID',
    duty_code VARCHAR(30) NOT NULL COMMENT '겸직 직책 코드(공통코드 DUTY_CODE 값)',
    start_date DATE NOT NULL COMMENT '적용 시작일',
    end_date DATE NULL COMMENT '적용 종료일(없으면 계속)',
    remark VARCHAR(300) NULL COMMENT '비고',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(삭제 시 N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_user_concurrent_post PRIMARY KEY (conc_id),
    KEY ix_conc_post_user (user_id, use_yn),
    KEY ix_conc_post_dept (dept_id, use_yn),
    CONSTRAINT ck_conc_post_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT ck_conc_post_period CHECK (end_date IS NULL OR start_date <= end_date),
    CONSTRAINT fk_conc_post_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT fk_conc_post_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_dept_manager (
    manager_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '부서 책임자 ID(PK)',
    dept_id BIGINT UNSIGNED NOT NULL COMMENT '부서 ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '책임자 사용자 ID',
    manager_type_code VARCHAR(10) NOT NULL COMMENT '구분(HEAD 부서장/DEPUTY 부책임자/CHARGE 담당자)',
    start_date DATE NOT NULL COMMENT '지정 시작일',
    end_date DATE NULL COMMENT '지정 종료일(없으면 계속)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(해제 시 N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_dept_manager PRIMARY KEY (manager_id),
    KEY ix_dept_manager_dept (dept_id, use_yn),
    KEY ix_dept_manager_user (user_id, use_yn),
    CONSTRAINT ck_dept_manager_type CHECK (manager_type_code IN ('HEAD', 'DEPUTY', 'CHARGE')),
    CONSTRAINT ck_dept_manager_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT ck_dept_manager_period CHECK (end_date IS NULL OR start_date <= end_date),
    CONSTRAINT fk_dept_manager_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id),
    CONSTRAINT fk_dept_manager_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_faq (
    faq_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'FAQ ID(PK)',
    category_code VARCHAR(30) NOT NULL COMMENT '분류(HR 인사·복무/GA 총무·복지/IT IT·계정·장비/APR 결재·문서/STD 데이터표준/SEC 정보보안)',
    question VARCHAR(200) NOT NULL COMMENT '질문',
    answer VARCHAR(4000) NOT NULL COMMENT '답변(일반 텍스트)',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '정렬 순서',
    view_cnt INT NOT NULL DEFAULT 0 COMMENT '조회수',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(삭제 시 N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_faq PRIMARY KEY (faq_id),
    KEY ix_faq_category (category_code, use_yn, sort_ordr),
    CONSTRAINT ck_faq_category CHECK (category_code IN ('HR', 'GA', 'IT', 'APR', 'STD', 'SEC')),
    CONSTRAINT ck_faq_use CHECK (use_yn IN ('Y', 'N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_banner (
    banner_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '배너·팝업 ID(PK)',
    banner_type_code VARCHAR(10) NOT NULL COMMENT '유형(BANNER 배너/POPUP 팝업)',
    position_code VARCHAR(20) NOT NULL COMMENT '게시 위치(HOME_TOP/HOME_MAIN/POPUP_CENTER)',
    title VARCHAR(100) NOT NULL COMMENT '제목',
    content VARCHAR(500) NULL COMMENT '내용·대체 텍스트(일반 텍스트)',
    link_url VARCHAR(300) NULL COMMENT '이동 주소(앱 내부 경로 또는 https 주소)',
    image_file_id BIGINT UNSIGNED NULL COMMENT '이미지 파일 ID(tb_file)',
    start_date DATE NOT NULL COMMENT '노출 시작일',
    end_date DATE NOT NULL COMMENT '노출 종료일',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '표시 순서',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부(삭제 시 N)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_banner PRIMARY KEY (banner_id),
    KEY ix_banner_period (use_yn, start_date, end_date),
    CONSTRAINT ck_banner_type CHECK (banner_type_code IN ('BANNER', 'POPUP')),
    CONSTRAINT ck_banner_position CHECK (position_code IN ('HOME_TOP', 'HOME_MAIN', 'POPUP_CENTER')),
    CONSTRAINT ck_banner_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT ck_banner_period CHECK (start_date <= end_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_batch_run (
    run_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '배치 실행 이력 ID(PK)',
    job_id BIGINT UNSIGNED NOT NULL COMMENT '배치 작업 ID',
    status_code VARCHAR(20) NOT NULL COMMENT '상태(SUCCESS/FAILED/RUNNING/RETRY_REQUESTED)',
    started_at DATETIME(3) NOT NULL COMMENT '시작 일시',
    finished_at DATETIME(3) NULL COMMENT '종료 일시',
    message VARCHAR(500) NULL COMMENT '결과 메시지(실패 원인 등)',
    retry_of_run_id BIGINT UNSIGNED NULL COMMENT '재처리 대상 실행 이력 ID',
    trigger_type_code VARCHAR(30) NOT NULL DEFAULT 'MANUAL' COMMENT '실행 유형(SCHEDULE/MANUAL/RERUN)',
    job_params_json VARCHAR(1000) NULL COMMENT '실행 파라미터 사본(JSON, 표시용)',
    reason VARCHAR(500) NULL COMMENT '수동 실행·재실행 사유',
    trace_id VARCHAR(64) NULL COMMENT '요청 추적 ID',
    read_cnt INT NULL COMMENT '읽은 건수(실행기가 보고한 경우)',
    write_cnt INT NULL COMMENT '저장 건수(실행기가 보고한 경우)',
    skip_cnt INT NULL COMMENT '건너뛴 건수(실행기가 보고한 경우)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_batch_run PRIMARY KEY (run_id),
    KEY ix_batch_run_job (job_id, started_at),
    KEY ix_batch_run_status (status_code, started_at),
    CONSTRAINT ck_batch_run_status CHECK (status_code IN ('SUCCESS', 'FAILED', 'RUNNING', 'RETRY_REQUESTED')),
    CONSTRAINT ck_batch_run_trigger CHECK (trigger_type_code IN ('SCHEDULE', 'MANUAL', 'RERUN')),
    CONSTRAINT fk_batch_run_job FOREIGN KEY (job_id) REFERENCES tb_batch_job (job_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_svc_request (
    svc_req_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '서비스 신청 ID(PK)',
    requester_id BIGINT UNSIGNED NOT NULL COMMENT '신청자 사용자 ID',
    svc_type_code VARCHAR(20) NOT NULL COMMENT '서비스 유형(IT/GA/HR/ETC)',
    title VARCHAR(100) NOT NULL COMMENT '신청 제목',
    content VARCHAR(2000) NOT NULL COMMENT '신청 내용(일반 텍스트)',
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' COMMENT '처리 상태(REQUESTED/IN_PROGRESS/COMPLETED/REJECTED/CANCELED)',
    result_comment VARCHAR(500) NULL COMMENT '처리 결과·반려 사유',
    handled_by VARCHAR(50) NULL COMMENT '처리자 로그인 ID',
    handled_at DATETIME(3) NULL COMMENT '최종 처리 일시',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_svc_request PRIMARY KEY (svc_req_id),
    KEY ix_svc_request_requester (requester_id, status_code, created_at),
    KEY ix_svc_request_status (status_code, created_at),
    CONSTRAINT ck_svc_request_status CHECK (status_code IN ('REQUESTED', 'IN_PROGRESS', 'COMPLETED', 'REJECTED', 'CANCELED')),
    CONSTRAINT fk_svc_request_user FOREIGN KEY (requester_id) REFERENCES tb_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_user_favorite (
    favorite_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '즐겨찾기 ID(PK)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '사용자 ID',
    menu_id BIGINT UNSIGNED NOT NULL COMMENT '즐겨찾기 메뉴 ID',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '표시 순서',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    CONSTRAINT pk_tb_user_favorite PRIMARY KEY (favorite_id),
    CONSTRAINT uk_user_favorite UNIQUE (user_id, menu_id),
    CONSTRAINT fk_user_favorite_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_user_favorite_menu FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_user_ntcn_setting (
    user_id BIGINT UNSIGNED NOT NULL COMMENT '사용자 ID',
    category_code VARCHAR(20) NOT NULL COMMENT '알림 분류(APPROVAL/LEAVE/SERVICE/NOTICE/BOARD)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '수신 여부(Y/N). 행이 없으면 수신(Y)으로 본다',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '생성자',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시',
    updated_by VARCHAR(50) NOT NULL COMMENT '변경자',
    web_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '웹 알림 수신동의',
    mail_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '메일 수신동의',
    sms_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT 'SMS 수신동의',
    talk_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '알림톡 수신 여부(Y/N)',
    CONSTRAINT pk_tb_user_ntcn_setting PRIMARY KEY (user_id, category_code),
    CONSTRAINT ck_user_ntcn_setting_cat CHECK (category_code IN ('APPROVAL', 'LEAVE', 'SERVICE', 'NOTICE', 'BOARD')),
    CONSTRAINT ck_user_ntcn_setting_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT ck_user_ntcn_channels CHECK (web_yn IN ('Y','N') AND mail_yn IN ('Y','N') AND sms_yn IN ('Y','N')),
    CONSTRAINT fk_user_ntcn_setting_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_inquiry (
    inquiry_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '문의 ID(PK)',
    requester_id BIGINT UNSIGNED NOT NULL COMMENT '작성자 사용자 ID',
    type_code VARCHAR(20) NOT NULL COMMENT '유형(QUESTION/ERROR/IMPROVEMENT)',
    title VARCHAR(100) NOT NULL COMMENT '문의 제목(일반 텍스트)',
    body VARCHAR(2000) NOT NULL COMMENT '문의 본문(일반 텍스트)',
    related_screen_code VARCHAR(20) NULL COMMENT '관련 WCP 메뉴 코드',
    status_code VARCHAR(20) NOT NULL DEFAULT 'RECEIVED' COMMENT '상태(RECEIVED/IN_PROGRESS/ANSWERED/CLOSED/CANCELED)',
    answer_body VARCHAR(2000) NULL COMMENT '공개 답변 본문',
    answered_at DATETIME(3) NULL COMMENT '답변 일시',
    answered_by VARCHAR(50) NULL COMMENT '답변자 로그인 ID',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NOT NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '변경 일시 및 낙관적 잠금 버전',
    updated_by VARCHAR(50) NOT NULL COMMENT '최종 변경자 ID',
    CONSTRAINT pk_tb_inquiry PRIMARY KEY (inquiry_id),
    KEY ix_tb_inquiry_requester (requester_id, created_at, inquiry_id),
    KEY ix_tb_inquiry_status (requester_id, status_code, created_at, inquiry_id),
    CONSTRAINT ck_tb_inquiry_type CHECK (type_code IN ('QUESTION', 'ERROR', 'IMPROVEMENT')),
    CONSTRAINT ck_tb_inquiry_status CHECK (status_code IN ('RECEIVED', 'IN_PROGRESS', 'ANSWERED', 'CLOSED', 'CANCELED')),
    CONSTRAINT ck_tb_inquiry_answer CHECK ((status_code IN ('ANSWERED', 'CLOSED') AND answer_body IS NOT NULL AND answered_at IS NOT NULL AND answered_by IS NOT NULL) OR (status_code NOT IN ('ANSWERED', 'CLOSED') AND answer_body IS NULL AND answered_at IS NULL AND answered_by IS NULL)),
    CONSTRAINT fk_tb_inquiry_requester FOREIGN KEY (requester_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_auth_request (
    auth_request_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '계정 요청 ID(PK)',
    request_type_code VARCHAR(20) NOT NULL COMMENT '요청 유형(SIGNUP/ID_RECOVERY/PASSWORD_RESET)',
    applicant_name VARCHAR(50) NOT NULL COMMENT '신청자 성명',
    login_id VARCHAR(50) NULL COMMENT '희망 또는 확인 대상 로그인 ID',
    dept_nm VARCHAR(100) NULL COMMENT '신청자 소속',
    email VARCHAR(100) NOT NULL COMMENT '회신용 이메일',
    mobile_no VARCHAR(20) NULL COMMENT '회신용 휴대전화번호',
    message VARCHAR(500) NULL COMMENT '가입 신청 사유',
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' COMMENT '처리 상태(REQUESTED/IN_PROGRESS/COMPLETED/REJECTED)',
    admin_comment VARCHAR(500) NULL COMMENT '관리자 처리 메모',
    processed_at DATETIME(3) NULL COMMENT '완료 또는 반려 처리 일시',
    processed_by VARCHAR(50) NULL COMMENT '완료 또는 반려 처리자',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '접수 일시',
    created_by VARCHAR(50) NULL COMMENT '접수자(로그인 전 요청은 NULL)',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자(로그인 전 요청은 NULL)',
    CONSTRAINT pk_tb_auth_request PRIMARY KEY (auth_request_id),
    KEY ix_tb_auth_request_status (status_code, created_at, auth_request_id),
    KEY ix_tb_auth_request_email (email, created_at),
    CONSTRAINT ck_tb_auth_request_type CHECK (request_type_code IN ('SIGNUP', 'ID_RECOVERY', 'PASSWORD_RESET')),
    CONSTRAINT ck_tb_auth_request_status CHECK (status_code IN ('REQUESTED', 'IN_PROGRESS', 'COMPLETED', 'REJECTED')),
    CONSTRAINT ck_tb_auth_request_processed CHECK ((status_code IN ('COMPLETED', 'REJECTED') AND processed_at IS NOT NULL AND processed_by IS NOT NULL) OR (status_code IN ('REQUESTED', 'IN_PROGRESS') AND processed_at IS NULL AND processed_by IS NULL))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_if_system (
    system_code VARCHAR(20) NOT NULL COMMENT 'Source system code',
    system_name VARCHAR(100) NOT NULL COMMENT 'Source system name',
    sync_mode VARCHAR(80) NOT NULL DEFAULT 'UNCONFIGURED' COMMENT 'Configured execution mode',
    enabled_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT 'Enabled Y/N',
    retry_limit INT NOT NULL DEFAULT 3 COMMENT 'Maximum retry reservations',
    sort_order INT NOT NULL DEFAULT 0 COMMENT 'Display order',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Created time',
    created_by VARCHAR(50) NOT NULL DEFAULT 'system' COMMENT 'Creator',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Updated time',
    updated_by VARCHAR(50) NOT NULL DEFAULT 'system' COMMENT 'Updater',
    CONSTRAINT pk_tb_if_system PRIMARY KEY (system_code),
    CONSTRAINT ck_if_system_enabled CHECK (enabled_yn IN ('Y','N')),
    CONSTRAINT ck_if_system_retries CHECK (retry_limit BETWEEN 1 AND 10)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_if_run (
    run_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Run ID',
    system_code VARCHAR(20) NOT NULL COMMENT 'Source code',
    job_code VARCHAR(64) NOT NULL COMMENT 'Interface job code',
    job_name VARCHAR(100) NOT NULL COMMENT 'Job name',
    direction VARCHAR(10) NOT NULL COMMENT 'IN or OUT',
    transaction_id VARCHAR(100) NOT NULL COMMENT 'Source transaction ID',
    status_code VARCHAR(20) NOT NULL COMMENT 'SUCCESS/FAILED/PARTIAL/RETRY_REQUESTED/RUNNING/DELAYED',
    request_url VARCHAR(512) NULL COMMENT 'Observed endpoint; never used as execution input',
    error_code VARCHAR(50) NULL COMMENT 'Safe error code',
    trace_id VARCHAR(64) NULL COMMENT 'Request trace ID',
    request_payload TEXT NULL COMMENT 'Access-controlled source request; response always masked',
    response_payload TEXT NULL COMMENT 'Access-controlled source response; response always masked',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Occurred time',
    created_by VARCHAR(50) NOT NULL COMMENT 'Recording actor',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Updated time',
    updated_by VARCHAR(50) NULL COMMENT 'Updater',
    CONSTRAINT pk_tb_if_run PRIMARY KEY (run_id),
    CONSTRAINT uk_if_run_transaction UNIQUE (system_code, transaction_id),
    KEY ix_if_run_date (created_at, system_code, status_code),
    CONSTRAINT ck_if_run_direction CHECK (direction IN ('IN','OUT')),
    CONSTRAINT ck_if_run_status CHECK (status_code IN ('SUCCESS','FAILED','PARTIAL','RETRY_REQUESTED','RUNNING','DELAYED')),
    CONSTRAINT fk_if_run_system FOREIGN KEY (system_code) REFERENCES tb_if_system (system_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_if_record (
    record_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT 'Record ID',
    run_id BIGINT UNSIGNED NOT NULL COMMENT 'Parent run',
    business_key VARCHAR(100) NOT NULL COMMENT 'Server-only business key',
    status_code VARCHAR(20) NOT NULL COMMENT 'SUCCESS/FAILED/RETRY_REQUESTED/RUNNING',
    attempts INT NOT NULL DEFAULT 0 COMMENT 'Reserved retry attempts',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Created time',
    created_by VARCHAR(50) NOT NULL COMMENT 'Recorder',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Updated time',
    updated_by VARCHAR(50) NULL COMMENT 'Updater',
    CONSTRAINT pk_tb_if_record PRIMARY KEY (record_id),
    CONSTRAINT uk_if_record_key UNIQUE (run_id, business_key),
    CONSTRAINT ck_if_record_status CHECK (status_code IN ('SUCCESS','FAILED','RETRY_REQUESTED','RUNNING')),
    CONSTRAINT ck_if_record_attempts CHECK (attempts >= 0),
    CONSTRAINT fk_if_record_run FOREIGN KEY (run_id) REFERENCES tb_if_run (run_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_if_request (
    request_id VARCHAR(36) NOT NULL COMMENT 'Caller idempotency UUID',
    request_spec VARCHAR(3000) NOT NULL COMMENT 'Canonical non-payload request scope',
    accepted_count INT NOT NULL COMMENT 'Queued record count',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Accepted time',
    created_by VARCHAR(50) NOT NULL COMMENT 'Authenticated operator',
    CONSTRAINT pk_tb_if_request PRIMARY KEY (request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_if_command (
    command_id VARCHAR(36) NOT NULL COMMENT 'Execution idempotency key',
    request_id VARCHAR(36) NOT NULL COMMENT 'Operator request ID',
    system_code VARCHAR(20) NOT NULL COMMENT 'Registered source',
    record_id BIGINT UNSIGNED NULL COMMENT 'Only this failed record may be replayed',
    command_type VARCHAR(10) NOT NULL COMMENT 'SYNC/RETRY',
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED' COMMENT 'REQUESTED/RUNNING/SUCCESS/FAILED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Accepted time',
    created_by VARCHAR(50) NOT NULL COMMENT 'Operator',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT 'Updated time',
    updated_by VARCHAR(50) NULL COMMENT 'Executor',
    CONSTRAINT pk_tb_if_command PRIMARY KEY (command_id),
    CONSTRAINT uk_if_command_request_record UNIQUE (request_id, record_id),
    KEY ix_if_command_pending (system_code, status_code, created_at),
    CONSTRAINT ck_if_command_status CHECK (status_code IN ('REQUESTED','RUNNING','SUCCESS','FAILED')),
    CONSTRAINT fk_if_command_request FOREIGN KEY (request_id) REFERENCES tb_if_request (request_id),
    CONSTRAINT fk_if_command_system FOREIGN KEY (system_code) REFERENCES tb_if_system (system_code),
    CONSTRAINT fk_if_command_record FOREIGN KEY (record_id) REFERENCES tb_if_record (record_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_aprv_form (
    aprv_form_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '결재 양식 ID(PK)',
    form_code VARCHAR(30) NOT NULL COMMENT '결재 양식 코드',
    form_nm VARCHAR(100) NOT NULL COMMENT '결재 양식명',
    aprv_type_code VARCHAR(20) NULL COMMENT '결재 유형 코드(tb_aprv_doc.aprv_type_code 와 같은 값)',
    form_desc VARCHAR(500) NULL COMMENT '양식 설명',
    form_tmpl TEXT NULL COMMENT '본문 양식(기본 서식)',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '표시 순서',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    default_line_json TEXT NULL COMMENT '양식별 기본 결재선 규칙(JSON)',
    biz_link_type VARCHAR(20) NULL COMMENT '연계 업무 구분(LEAVE 휴가, SVC 서비스 신청 등)',
    keep_years INT NULL COMMENT '문서 보존 년한(년, NULL 이면 영구/기본 정책)',
    delegate_role VARCHAR(50) NULL COMMENT '전결 가능 직책 코드(예: TEAM_LEAD)',
    CONSTRAINT pk_tb_aprv_form PRIMARY KEY (aprv_form_id),
    CONSTRAINT uk_aprv_form_code UNIQUE (form_code),
    CONSTRAINT ck_aprv_form_use CHECK (use_yn IN ('Y','N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_meet_room (
    room_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '회의실 ID(PK)',
    room_code VARCHAR(30) NOT NULL COMMENT '회의실 코드',
    room_nm VARCHAR(100) NOT NULL COMMENT '회의실명',
    location_desc VARCHAR(200) NULL COMMENT '위치',
    capacity INT NOT NULL DEFAULT 1 COMMENT '수용 인원',
    room_meta_json TEXT NULL COMMENT '회의실 스펙 JSON(floor, capacity, equip[], openHm, closeHm)',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '사용 여부',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_meet_room PRIMARY KEY (room_id),
    CONSTRAINT uk_meet_room_code UNIQUE (room_code),
    CONSTRAINT ck_meet_room_cap CHECK (capacity >= 1),
    CONSTRAINT ck_meet_room_use CHECK (use_yn IN ('Y','N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_meet_rsv (
    rsv_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '회의실 예약 ID(PK)',
    room_id BIGINT UNSIGNED NOT NULL COMMENT '회의실 ID(tb_meet_room)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '예약자 사용자 ID(tb_user)',
    rsv_date DATE NOT NULL COMMENT '예약 일자',
    start_hm CHAR(4) NOT NULL COMMENT '시작 시각(HHmm)',
    end_hm CHAR(4) NOT NULL COMMENT '종료 시각(HHmm)',
    dept_id BIGINT UNSIGNED NULL COMMENT '예약자 소속 부서 ID(tb_dept)',
    title VARCHAR(100) NOT NULL COMMENT '회의 제목',
    attendee_json TEXT NULL COMMENT '참석자 ID 배열 JSON',
    memo_txt VARCHAR(1000) NULL COMMENT '비고·비품 요청사항',
    status_code VARCHAR(20) NOT NULL DEFAULT 'RESERVED' COMMENT '예약 상태(RESERVED 예약확정, CANCELED 취소, NOSHOW 미입실)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_meet_rsv PRIMARY KEY (rsv_id),
    CONSTRAINT uk_meet_rsv_slot UNIQUE (room_id, rsv_date, start_hm, end_hm),
    CONSTRAINT ck_meet_rsv_time CHECK (start_hm < end_hm),
    CONSTRAINT ck_meet_rsv_status CHECK (status_code IN ('RESERVED','CANCELED','NOSHOW')),
    CONSTRAINT fk_meet_rsv_room FOREIGN KEY (room_id) REFERENCES tb_meet_room (room_id),
    CONSTRAINT fk_meet_rsv_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT fk_meet_rsv_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_survey_event_rsp (
    rsp_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '설문·행사 응답 ID(PK)',
    post_id BIGINT UNSIGNED NOT NULL COMMENT '대상 게시글 ID(tb_board_post, 설문·행사 게시판 글)',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '응답자 사용자 ID(tb_user)',
    rsp_type_code VARCHAR(20) NOT NULL COMMENT '응답 유형(SURVEY 설문, EVENT 행사 신청)',
    rsp_cntnt VARCHAR(4000) NULL COMMENT '응답 내용',
    status_code VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED' COMMENT '상태(DRAFT 임시저장, SUBMITTED 제출, CANCELED 취소)',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_survey_event_rsp PRIMARY KEY (rsp_id),
    CONSTRAINT uk_survey_event_rsp UNIQUE (post_id, user_id),
    CONSTRAINT ck_survey_event_rsp_type CHECK (rsp_type_code IN ('SURVEY','EVENT')),
    CONSTRAINT ck_survey_event_rsp_status CHECK (status_code IN ('DRAFT','SUBMITTED','CANCELED')),
    CONSTRAINT fk_survey_event_rsp_post FOREIGN KEY (post_id) REFERENCES tb_board_post (post_id),
    CONSTRAINT fk_survey_event_rsp_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_dev_doc_table (
    doc_id BIGINT UNSIGNED NOT NULL COMMENT '개발 문서 ID(tb_dev_doc)',
    tbl_nm VARCHAR(64) NOT NULL COMMENT '관련 테이블 물리명',
    sort_ordr INT NOT NULL DEFAULT 0 COMMENT '표시 순서',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '최초 생성 일시',
    created_by VARCHAR(50) NULL COMMENT '최초 생성자 ID',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '최종 변경 일시',
    updated_by VARCHAR(50) NULL COMMENT '최종 수정자 ID',
    CONSTRAINT pk_tb_dev_doc_table PRIMARY KEY (doc_id, tbl_nm),
    CONSTRAINT fk_dev_doc_table_doc FOREIGN KEY (doc_id) REFERENCES tb_dev_doc (doc_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- EVENT PARTICIPATION 2026-12-21
-- =====================================================================
-- 파일명      : database/../wcps-api/src/main/resources/db/dev/create_schema.sql
-- 프로그램 목적: dev(MariaDB 10.11) 최종 스키마 전체 DDL
-- 내용       : V001__create_tables.sql + CHANGEDDL(UNIQUE KEY, updated_at DATETIME(3), 컬럼 추가) 의 최종 구조. 테이블 3개.
-- 재실행      : CREATE TABLE IF NOT EXISTS 라 이미 있는 테이블은 건드리지 않는다(구조 변경은 CHANGEDDL/CHANGESQL 로).
--               완전히 새로 만들 때만 아래 [선택] DROP 구간의 주석을 풀어 실행한다. DDL 은 즉시 커밋되므로 실행 전 백업.
-- 순서        : FK 검사를 끄고 테이블(PK·UNIQUE·CHECK·FK·인덱스 포함)을 만든 뒤 다시 켠다. 운영 DB 실행 금지.
-- 생성 도구   : database/tools/build_db_scripts.py (직접 고치지 말고 원본을 고친 뒤 재생성)
-- =====================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- [선택] 전체 초기화 (주의: 데이터가 모두 삭제된다)
-- DROP TABLE IF EXISTS tb_event_target;
-- DROP TABLE IF EXISTS tb_event_application;
-- DROP TABLE IF EXISTS tb_event;

-- ---------------------------------------------------------------------
-- 테이블 생성
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tb_event (
    event_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '행사 ID',
    sys_id BIGINT UNSIGNED NOT NULL COMMENT '시스템 ID',
    event_type_code VARCHAR(30) NOT NULL COMMENT '행사 유형',
    title VARCHAR(200) NOT NULL COMMENT '행사명',
    description TEXT NULL COMMENT '행사 설명',
    place VARCHAR(200) NOT NULL COMMENT '장소',
    starts_at DATETIME(3) NOT NULL COMMENT '시작 일시 UTC',
    ends_at DATETIME(3) NOT NULL COMMENT '종료 일시 UTC',
    apply_from DATETIME(3) NOT NULL COMMENT '신청 시작 UTC',
    apply_to DATETIME(3) NOT NULL COMMENT '신청 마감 UTC',
    cancel_to DATETIME(3) NULL COMMENT '취소 마감 UTC',
    max_cnt INT NULL COMMENT '정원 NULL 무제한',
    applied_cnt INT NOT NULL DEFAULT 0 COMMENT '확정 인원',
    waitlist_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '대기 허용',
    waitlist_max INT NULL COMMENT '대기 상한',
    scope_type_code VARCHAR(20) NOT NULL DEFAULT 'COMPANY' COMMENT '신청 대상',
    owner_dept_id BIGINT UNSIGNED NULL COMMENT '주관 부서',
    manager_user_id BIGINT UNSIGNED NULL COMMENT '담당자',
    fee_amt INT NOT NULL DEFAULT 0 COMMENT '참가비',
    work_credit_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '근무 인정 표시',
    apply_form_json JSON NULL COMMENT '신청 항목 정의',
    file_grp_id BIGINT UNSIGNED NULL COMMENT '첨부 그룹',
    status_code VARCHAR(20) NOT NULL DEFAULT 'DRAFT' COMMENT '행사 상태',
    version INT NOT NULL DEFAULT 1 COMMENT '변경 버전',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    KEY ix_tb_event_list (sys_id, status_code, apply_to, event_id),
    CONSTRAINT pk_tb_event PRIMARY KEY (event_id),
    CONSTRAINT ck_tb_event_dates CHECK (ends_at > starts_at AND apply_to >= apply_from AND apply_to <= starts_at),
    CONSTRAINT ck_tb_event_status CHECK (status_code IN ('DRAFT','PUBLISHED','CLOSED','CANCELED')),
    CONSTRAINT ck_tb_event_scope CHECK (scope_type_code IN ('COMPANY','DEPT')),
    CONSTRAINT ck_tb_event_yn CHECK (waitlist_yn IN ('Y','N') AND work_credit_yn IN ('Y','N')),
    CONSTRAINT fk_tb_event_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id),
    CONSTRAINT fk_tb_event_owner_dept FOREIGN KEY (owner_dept_id) REFERENCES tb_dept (dept_id),
    CONSTRAINT fk_tb_event_manager FOREIGN KEY (manager_user_id) REFERENCES tb_user (user_id),
    CONSTRAINT fk_tb_event_file_grp FOREIGN KEY (file_grp_id) REFERENCES tb_file_grp (file_grp_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_event_application (
    application_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '신청 ID',
    event_id BIGINT UNSIGNED NOT NULL COMMENT '행사 ID',
    user_id BIGINT UNSIGNED NOT NULL COMMENT '신청 사용자',
    status_code VARCHAR(20) NOT NULL COMMENT '신청 상태',
    waitlist_no INT NULL COMMENT '접수 당시 대기 번호',
    option_json JSON NULL COMMENT '신청 항목 답',
    memo VARCHAR(200) NULL COMMENT '신청 메모',
    add_calendar_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '내 일정 등록 선택',
    schedule_id BIGINT UNSIGNED NULL COMMENT '연동 개인 일정',
    applied_at DATETIME(3) NOT NULL COMMENT '신청 일시 UTC',
    canceled_at DATETIME(3) NULL COMMENT '취소 일시 UTC',
    promoted_at DATETIME(3) NULL COMMENT '대기 확정 일시 UTC',
    cancel_reason_code VARCHAR(30) NULL COMMENT '취소 사유',
    version INT NOT NULL DEFAULT 1 COMMENT '변경 버전',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    KEY ix_tb_event_application_wait (event_id, status_code, applied_at, application_id),
    CONSTRAINT pk_tb_event_application PRIMARY KEY (application_id),
    CONSTRAINT uk_tb_event_application_user UNIQUE (event_id, user_id),
    CONSTRAINT ck_tb_event_application_status CHECK (status_code IN ('APPLIED','WAITING','CANCELED','ATTENDED','NO_SHOW')),
    CONSTRAINT ck_tb_event_application_calendar CHECK (add_calendar_yn IN ('Y','N')),
    CONSTRAINT fk_tb_event_application_event FOREIGN KEY (event_id) REFERENCES tb_event (event_id),
    CONSTRAINT fk_tb_event_application_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id),
    CONSTRAINT fk_tb_event_application_schedule FOREIGN KEY (schedule_id) REFERENCES tb_personal_schedule (schedule_id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tb_event_target (
    event_id BIGINT UNSIGNED NOT NULL COMMENT '행사 ID',
    dept_id BIGINT UNSIGNED NOT NULL COMMENT '대상 부서',
    include_sub_yn CHAR(1) NOT NULL DEFAULT 'Y' COMMENT '하위 부서 포함',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    KEY ix_tb_event_target_dept (dept_id, event_id),
    CONSTRAINT pk_tb_event_target PRIMARY KEY (event_id, dept_id),
    CONSTRAINT ck_tb_event_target_yn CHECK (include_sub_yn IN ('Y','N')),
    CONSTRAINT fk_tb_event_target_event FOREIGN KEY (event_id) REFERENCES tb_event (event_id),
    CONSTRAINT fk_tb_event_target_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;
-- DRAFT SUBMISSION 2026-12-21
-- =====================================================================
-- 파일명      : database/../wcps-api/src/main/resources/db/dev/create_schema.sql
-- 프로그램 목적: dev(MariaDB 10.11) 최종 스키마 전체 DDL
-- 내용       : V001__create_tables.sql + CHANGEDDL(UNIQUE KEY, updated_at DATETIME(3), 컬럼 추가) 의 최종 구조. 테이블 1개.
-- 재실행      : CREATE TABLE IF NOT EXISTS 라 이미 있는 테이블은 건드리지 않는다(구조 변경은 CHANGEDDL/CHANGESQL 로).
--               완전히 새로 만들 때만 아래 [선택] DROP 구간의 주석을 풀어 실행한다. DDL 은 즉시 커밋되므로 실행 전 백업.
-- 순서        : FK 검사를 끄고 테이블(PK·UNIQUE·CHECK·FK·인덱스 포함)을 만든 뒤 다시 켠다. 운영 DB 실행 금지.
-- 생성 도구   : database/tools/build_db_scripts.py (직접 고치지 말고 원본을 고친 뒤 재생성)
-- =====================================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- [선택] 전체 초기화 (주의: 데이터가 모두 삭제된다)
-- DROP TABLE IF EXISTS tb_aprv_form_fav;

-- ---------------------------------------------------------------------
-- 테이블 생성
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS tb_aprv_form_fav (
    user_id BIGINT UNSIGNED NOT NULL COMMENT '사용자 ID',
    form_id BIGINT UNSIGNED NOT NULL COMMENT '양식 ID',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '등록 일시',
    KEY ix_tb_aprv_form_fav_form (form_id),
    CONSTRAINT pk_tb_aprv_form_fav PRIMARY KEY (user_id, form_id),
    CONSTRAINT fk_tb_aprv_form_fav_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE,
    CONSTRAINT fk_tb_aprv_form_fav_form FOREIGN KEY (form_id) REFERENCES tb_aprv_form (aprv_form_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

SET FOREIGN_KEY_CHECKS = 1;

-- [변경 2026.12.30] 홈 오늘의 정보 : 원천(사용 여부·실패 횟수)
CREATE TABLE IF NOT EXISTS tb_info_source (
    info_code VARCHAR(30) NOT NULL COMMENT '카드 코드',
    source_nm VARCHAR(100) NOT NULL COMMENT '화면에 표시할 출처',
    stale_min INT NOT NULL COMMENT '지연 판정 분',
    use_yn CHAR(1) NOT NULL DEFAULT 'N' COMMENT '사용 여부',
    fail_cnt INT NOT NULL DEFAULT 0 COMMENT '연속 실패 횟수',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '등록 일시',
    created_by VARCHAR(50) NULL COMMENT '등록자 ID',
    updated_at DATETIME(3) NULL COMMENT '수정 일시',
    updated_by VARCHAR(50) NULL COMMENT '수정자 ID',
    CONSTRAINT pk_tb_info_source PRIMARY KEY (info_code),
    CONSTRAINT ck_info_source_stale CHECK (stale_min > 0),
    CONSTRAINT ck_info_source_use CHECK (use_yn IN ('Y', 'N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='정보 원천';

-- [변경 2026.12.30] 홈 오늘의 정보 : 수집값(원천·지역·기준시각별 1건)
CREATE TABLE IF NOT EXISTS tb_info_snapshot (
    snapshot_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '식별자(PK)',
    info_code VARCHAR(30) NOT NULL COMMENT '카드 코드',
    region_key VARCHAR(40) NOT NULL DEFAULT 'ALL' COMMENT '지역·측정소',
    base_at DATETIME(3) NOT NULL COMMENT '원천 기준시각(KST)',
    payload_json LONGTEXT NOT NULL COMMENT '정리한 값(JSON)',
    collected_at DATETIME(3) NOT NULL COMMENT '수집 일시',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '등록 일시',
    created_by VARCHAR(50) NULL COMMENT '등록자 ID',
    updated_at DATETIME(3) NULL COMMENT '수정 일시',
    updated_by VARCHAR(50) NULL COMMENT '수정자 ID',
    CONSTRAINT pk_tb_info_snapshot PRIMARY KEY (snapshot_id),
    CONSTRAINT uk_info_snapshot UNIQUE (info_code, region_key, base_at),
    CONSTRAINT ck_info_snapshot_json CHECK (JSON_VALID(payload_json)),
    CONSTRAINT fk_info_snapshot_source FOREIGN KEY (info_code) REFERENCES tb_info_source (info_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='정보 수집값';
CREATE INDEX IF NOT EXISTS ix_info_snapshot_base ON tb_info_snapshot (info_code, base_at);
