-- =====================================================================
-- 파일명      : database/h2/h2_crt_schema.sql
-- 프로그램 목적: local(H2 인메모리, MODE=MariaDB) 최종 스키마. 기동 시 이 파일 하나로 모든 테이블을 만든다.
-- 생성 방법   : database/tools/generate_h2_schema.py 가 아래 두 파일을 해석해 생성한다 (직접 고치지 말고 원본을 고친 뒤 재생성).
--                 · database/migration/V001__create_tables.sql        (MariaDB 단일 원본 DDL)
--                 · database/seed/CHANGEDDL_2026-11.sql      (dev 정렬: UNIQUE KEY, updated_at DATETIME(3))
-- 증분 반영   : V003__partner_management.sql의 거래처 3개 테이블을 포함한다.
-- 변환 규칙   : COMMENT → COMMENT ON, AUTO_INCREMENT → IDENTITY, UNSIGNED·ENGINE·CHARSET 제거, 복합 ALTER → 절 단위 분해
-- 실행 순서   : ① 기존 테이블 삭제(재실행 대비) → ② 테이블 생성(PK·UNIQUE·CHECK 포함) → ③ 외래키 → ④ 인덱스
--               → ⑤ 설명(COMMENT ON) → ⑥ 식별자(IDENTITY) 시작 번호 보정. 이후 h2_crt_data.sql 이 적재된다.
-- 테이블 수   : 79
-- ---------------------------------------------------------------------
-- 변경이력
--   2026.11.15  WCPS  V001 전체 해석 방식으로 재작성 (기존: V001 + 보정 스크립트 2단계 → 단일 최종 스키마)
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 기존 테이블 삭제 (devtools 재시작 등으로 같은 메모리 DB 에 다시 실행해도 오류 없이 재생성)
-- ---------------------------------------------------------------------
-- [변경 2026.12.28] 공유 인메모리 DB 재초기화 시 거래처 외래키부터 역순으로 정리한다.
DROP TABLE IF EXISTS tb_bp_req CASCADE;
DROP TABLE IF EXISTS tb_bp_contact CASCADE;
DROP TABLE IF EXISTS tb_bp CASCADE;
DROP TABLE IF EXISTS tb_dev_doc_table CASCADE;
DROP TABLE IF EXISTS tb_survey_event_rsp CASCADE;
DROP TABLE IF EXISTS tb_meet_rsv CASCADE;
DROP TABLE IF EXISTS tb_meet_room CASCADE;
DROP TABLE IF EXISTS tb_aprv_form CASCADE;
DROP TABLE IF EXISTS tb_if_command CASCADE;
DROP TABLE IF EXISTS tb_if_request CASCADE;
DROP TABLE IF EXISTS tb_if_record CASCADE;
DROP TABLE IF EXISTS tb_if_run CASCADE;
DROP TABLE IF EXISTS tb_if_system CASCADE;
DROP TABLE IF EXISTS tb_auth_request CASCADE;
DROP TABLE IF EXISTS tb_inquiry CASCADE;
DROP TABLE IF EXISTS tb_user_ntcn_setting CASCADE;
DROP TABLE IF EXISTS tb_user_favorite CASCADE;
DROP TABLE IF EXISTS tb_svc_request CASCADE;
DROP TABLE IF EXISTS tb_batch_run CASCADE;
DROP TABLE IF EXISTS tb_banner CASCADE;
DROP TABLE IF EXISTS tb_faq CASCADE;
DROP TABLE IF EXISTS tb_dept_manager CASCADE;
DROP TABLE IF EXISTS tb_user_concurrent_post CASCADE;
DROP TABLE IF EXISTS tb_dev_build CASCADE;
DROP TABLE IF EXISTS tb_dev_milestone CASCADE;
DROP TABLE IF EXISTS tb_dev_task CASCADE;
DROP TABLE IF EXISTS tb_dev_doc CASCADE;
DROP TABLE IF EXISTS tb_std_request CASCADE;
DROP TABLE IF EXISTS tb_std_term_word CASCADE;
DROP TABLE IF EXISTS tb_std_term CASCADE;
DROP TABLE IF EXISTS tb_std_word CASCADE;
DROP TABLE IF EXISTS tb_std_domain CASCADE;
DROP TABLE IF EXISTS tb_leave_request CASCADE;
DROP TABLE IF EXISTS tb_leave_balance CASCADE;
DROP TABLE IF EXISTS tb_attendance CASCADE;
DROP TABLE IF EXISTS tb_doc_share CASCADE;
DROP TABLE IF EXISTS tb_doc_document CASCADE;
DROP TABLE IF EXISTS tb_user_leave CASCADE;
DROP TABLE IF EXISTS tb_aprv_line CASCADE;
DROP TABLE IF EXISTS tb_aprv_doc CASCADE;
DROP TABLE IF EXISTS tb_notice_read CASCADE;
DROP TABLE IF EXISTS tb_notice_target CASCADE;
DROP TABLE IF EXISTS tb_notice CASCADE;
DROP TABLE IF EXISTS tb_ops_check CASCADE;
DROP TABLE IF EXISTS tb_master_change_his CASCADE;
DROP TABLE IF EXISTS tb_user_transfer CASCADE;
DROP TABLE IF EXISTS tb_batch_job CASCADE;
DROP TABLE IF EXISTS tb_category CASCADE;
DROP TABLE IF EXISTS tb_biz_calendar CASCADE;
DROP TABLE IF EXISTS tb_personal_schedule CASCADE;
DROP TABLE IF EXISTS tb_board_author CASCADE;
DROP TABLE IF EXISTS tb_board_post_like CASCADE;
DROP TABLE IF EXISTS tb_board_post_read CASCADE;
DROP TABLE IF EXISTS tb_board_comment CASCADE;
DROP TABLE IF EXISTS tb_board_post CASCADE;
DROP TABLE IF EXISTS tb_board CASCADE;
DROP TABLE IF EXISTS tb_file_policy_ext CASCADE;
DROP TABLE IF EXISTS tb_user_group_auth CASCADE;
DROP TABLE IF EXISTS tb_user_group_member CASCADE;
DROP TABLE IF EXISTS tb_user_group CASCADE;
DROP TABLE IF EXISTS tb_user_author_his CASCADE;
DROP TABLE IF EXISTS tb_sys_log CASCADE;
DROP TABLE IF EXISTS tb_ntcn_his CASCADE;
DROP TABLE IF EXISTS tb_ntcn_tmpl CASCADE;
DROP TABLE IF EXISTS tb_file CASCADE;
DROP TABLE IF EXISTS tb_file_grp CASCADE;
DROP TABLE IF EXISTS tb_file_policy CASCADE;
DROP TABLE IF EXISTS tb_cmmn_msg CASCADE;
DROP TABLE IF EXISTS tb_uom_position_standard_his CASCADE;
DROP TABLE IF EXISTS tb_uom_position_standard_sys CASCADE;
DROP TABLE IF EXISTS tb_uom_position_standard CASCADE;
DROP TABLE IF EXISTS tb_cmmn_code CASCADE;
DROP TABLE IF EXISTS tb_cmmn_code_grp CASCADE;
DROP TABLE IF EXISTS tb_menu_prog CASCADE;
DROP TABLE IF EXISTS tb_author_prog CASCADE;
DROP TABLE IF EXISTS tb_author_menu CASCADE;
DROP TABLE IF EXISTS tb_prog_api_map CASCADE;
DROP TABLE IF EXISTS tb_prog CASCADE;
DROP TABLE IF EXISTS tb_menu CASCADE;
DROP TABLE IF EXISTS tb_user_author CASCADE;
DROP TABLE IF EXISTS tb_author_grp CASCADE;
DROP TABLE IF EXISTS tb_sec_policy CASCADE;
DROP TABLE IF EXISTS tb_sys_config CASCADE;
DROP TABLE IF EXISTS tb_employee CASCADE;
DROP TABLE IF EXISTS tb_user CASCADE;
DROP TABLE IF EXISTS tb_dept CASCADE;
DROP TABLE IF EXISTS tb_sys CASCADE;

-- ---------------------------------------------------------------------
-- 2. 테이블 생성
-- ---------------------------------------------------------------------
CREATE TABLE tb_sys (
    sys_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_code VARCHAR(20) NOT NULL,
    sys_nm VARCHAR(100) NOT NULL,
    sys_desc VARCHAR(500) NULL,
    domain_url VARCHAR(255) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_sys PRIMARY KEY (sys_id),
    CONSTRAINT uk_tb_sys_code UNIQUE (sys_code)
);

CREATE TABLE tb_dept (
    dept_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    parent_id BIGINT NULL,
    dept_code VARCHAR(10) NOT NULL,
    dept_nm VARCHAR(100) NOT NULL,
    dept_nm_en VARCHAR(100) NULL,
    dept_type_code VARCHAR(20) NOT NULL DEFAULT 'TEAM',
    source_code VARCHAR(10) NOT NULL DEFAULT 'LOCAL',
    portal_visible_yn CHAR(1) NOT NULL DEFAULT 'Y',
    approval_auto_yn CHAR(1) NOT NULL DEFAULT 'N',
    valid_from DATE NOT NULL DEFAULT '1900-01-01',
    valid_to DATE NOT NULL DEFAULT '9999-12-31',
    dept_desc VARCHAR(500) NULL,
    dept_path VARCHAR(500) NULL,
    dept_level INT NOT NULL DEFAULT 1,
    sort_ordr INT NOT NULL DEFAULT 0,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_dept PRIMARY KEY (dept_id),
    CONSTRAINT uk_tb_dept_code UNIQUE (dept_code),
    CONSTRAINT ck_dept_source CHECK (source_code IN ('HR','LOCAL')),
    CONSTRAINT ck_dept_type CHECK (dept_type_code IN ('HQ','DIVISION','TEAM','PART','TF')),
    CONSTRAINT ck_dept_portal CHECK (portal_visible_yn IN ('Y','N')),
    CONSTRAINT ck_dept_auto CHECK (approval_auto_yn IN ('Y','N')),
    CONSTRAINT ck_dept_period CHECK (valid_from <= valid_to)
);

CREATE TABLE tb_user (
    user_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    external_no VARCHAR(30) NULL,
    user_nm_en VARCHAR(100) NULL,
    extension_tel VARCHAR(30) NULL,
    admin_memo VARCHAR(500) NULL,
    valid_from DATE NOT NULL DEFAULT '1900-01-01',
    valid_to DATE NOT NULL DEFAULT '9999-12-31',
    auth_version BIGINT NOT NULL DEFAULT 0,
    login_id VARCHAR(50) NOT NULL,
    employee_id BIGINT NULL,
    user_nm VARCHAR(50) NULL,
    password_hash VARCHAR(255) NULL,
    auth_type_code VARCHAR(20) NOT NULL DEFAULT 'LOCAL',
    dept_id BIGINT NULL,
    position_code VARCHAR(20) NULL,
    duty_code VARCHAR(20) NULL,
    email VARCHAR(100) NULL,
    mobile_no VARCHAR(20) NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    password_err_cnt INT NOT NULL DEFAULT 0,
    lock_yn CHAR(1) NOT NULL DEFAULT 'N',
    locked_at DATETIME(3) NULL,
    last_login_at DATETIME(3) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    password_hist_json TEXT NULL,
    password_chg_at DATETIME(3) NULL,
    work_desc VARCHAR(500) NULL,
    photo_file_id BIGINT NULL,
    pref_json TEXT NULL,
    CONSTRAINT pk_tb_user PRIMARY KEY (user_id),
    CONSTRAINT uk_user_external_no UNIQUE (external_no),
    CONSTRAINT uk_tb_user_employee UNIQUE (employee_id),
    CONSTRAINT uk_tb_user_login_id UNIQUE (login_id),
    CONSTRAINT ck_user_period CHECK (valid_from <= valid_to),
    CONSTRAINT chk_tb_user_profile CHECK ((employee_id IS NULL AND user_nm IS NOT NULL) OR (employee_id IS NOT NULL AND user_nm IS NULL AND dept_id IS NULL AND position_code IS NULL AND duty_code IS NULL AND email IS NULL AND mobile_no IS NULL))
);

CREATE TABLE tb_employee (
    employee_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    employee_no VARCHAR(30) NOT NULL,
    employee_card_no VARCHAR(50) NULL,
    employee_nm VARCHAR(50) NOT NULL,
    dept_id BIGINT NOT NULL,
    position_code VARCHAR(20) NULL,
    duty_code VARCHAR(20) NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    email VARCHAR(100) NULL,
    mobile_no VARCHAR(20) NULL,
    extension_no VARCHAR(10) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_employee PRIMARY KEY (employee_id),
    CONSTRAINT uk_tb_employee_sys_no UNIQUE (sys_id, employee_no),
    CONSTRAINT uk_tb_employee_sys_card UNIQUE (sys_id, employee_card_no),
    CONSTRAINT chk_tb_employee_status CHECK (status_code IN ('ACTIVE', 'ON_LEAVE', 'RETIRED')),
    CONSTRAINT chk_tb_employee_use_yn CHECK (use_yn IN ('Y', 'N'))
);

CREATE TABLE tb_sys_config (
    config_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    config_key VARCHAR(50) NOT NULL,
    config_val VARCHAR(500) NOT NULL,
    value_type_code VARCHAR(20) NOT NULL DEFAULT 'STRING',
    secret_yn CHAR(1) NOT NULL DEFAULT 'N',
    config_desc VARCHAR(255) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    conf_cat_code VARCHAR(20) NOT NULL DEFAULT 'ETC',
    CONSTRAINT pk_tb_sys_config PRIMARY KEY (config_id),
    CONSTRAINT uk_tb_sys_config_key UNIQUE (sys_id, config_key)
);

CREATE TABLE tb_sec_policy (
    policy_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    password_change_cycle INT NOT NULL DEFAULT 90,
    max_err_cnt INT NOT NULL DEFAULT 5,
    session_timeout_min INT NOT NULL DEFAULT 30,
    password_min_length INT NOT NULL DEFAULT 8,
    password_complexity_code VARCHAR(20) NOT NULL DEFAULT 'MIXED',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    password_history_cnt INT NOT NULL DEFAULT 3,
    password_rule_json TEXT NULL,
    CONSTRAINT pk_tb_sec_policy PRIMARY KEY (policy_id)
);

CREATE TABLE tb_author_grp (
    author_grp_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    author_grp_code VARCHAR(20) NOT NULL,
    author_grp_nm VARCHAR(100) NOT NULL,
    author_desc VARCHAR(500) NULL,
    data_scope_code VARCHAR(20) NOT NULL DEFAULT 'ALL',
    role_type_code VARCHAR(20) NOT NULL DEFAULT 'BIZ',
    prio_ord INT NOT NULL DEFAULT 100,
    act_read_yn CHAR(1) NOT NULL DEFAULT 'Y',
    act_create_yn CHAR(1) NOT NULL DEFAULT 'N',
    act_update_yn CHAR(1) NOT NULL DEFAULT 'N',
    act_delete_yn CHAR(1) NOT NULL DEFAULT 'N',
    act_appr_yn CHAR(1) NOT NULL DEFAULT 'N',
    act_excel_yn CHAR(1) NOT NULL DEFAULT 'N',
    act_unmask_yn CHAR(1) NOT NULL DEFAULT 'N',
    sys_dflt_yn CHAR(1) NOT NULL DEFAULT 'N',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_author_grp PRIMARY KEY (author_grp_id),
    CONSTRAINT uk_tb_author_grp_code UNIQUE (sys_id, author_grp_code),
    CONSTRAINT ck_author_grp_type CHECK (role_type_code IN ('SYS', 'BIZ')),
    CONSTRAINT ck_author_grp_prio CHECK (prio_ord BETWEEN 1 AND 9999),
    CONSTRAINT ck_author_grp_acts CHECK (act_read_yn IN ('Y','N') AND act_create_yn IN ('Y','N') AND act_update_yn IN ('Y','N') AND act_delete_yn IN ('Y','N') AND act_appr_yn IN ('Y','N') AND act_excel_yn IN ('Y','N') AND act_unmask_yn IN ('Y','N') AND sys_dflt_yn IN ('Y','N'))
);

CREATE TABLE tb_user_author (
    user_author_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    sys_id BIGINT NOT NULL,
    author_grp_id BIGINT NOT NULL,
    valid_from DATE NULL,
    valid_to DATE NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    grant_reason VARCHAR(500) NULL,
    data_scope_code VARCHAR(20) NULL,
    expire_logged_yn CHAR(1) NOT NULL DEFAULT 'N',
    CONSTRAINT pk_tb_user_author PRIMARY KEY (user_author_id),
    CONSTRAINT uk_tb_user_author UNIQUE (user_id, author_grp_id)
);

CREATE TABLE tb_menu (
    menu_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    parent_menu_id BIGINT NULL,
    menu_code VARCHAR(20) NOT NULL,
    menu_nm VARCHAR(100) NOT NULL,
    menu_type_code VARCHAR(20) NOT NULL DEFAULT 'main',
    menu_url VARCHAR(255) NULL,
    icon_code VARCHAR(50) NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    display_yn CHAR(1) NOT NULL DEFAULT 'Y',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    menu_desc VARCHAR(300) NULL,
    sys_menu_yn CHAR(1) NOT NULL DEFAULT 'N',
    version INT NOT NULL DEFAULT 0,
    portal_type_code VARCHAR(20) NOT NULL DEFAULT 'USER',
    supp_read_yn CHAR(1) NOT NULL DEFAULT 'Y',
    supp_create_yn CHAR(1) NOT NULL DEFAULT 'Y',
    supp_update_yn CHAR(1) NOT NULL DEFAULT 'Y',
    supp_delete_yn CHAR(1) NOT NULL DEFAULT 'Y',
    supp_excel_yn CHAR(1) NOT NULL DEFAULT 'Y',
    CONSTRAINT pk_tb_menu PRIMARY KEY (menu_id),
    CONSTRAINT uk_tb_menu_code UNIQUE (sys_id, menu_code)
);

CREATE TABLE tb_prog (
    prog_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    prog_code VARCHAR(50) NOT NULL,
    prog_nm VARCHAR(100) NOT NULL,
    prog_url VARCHAR(255) NOT NULL,
    http_method VARCHAR(10) NOT NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    prog_type_cd VARCHAR(3) NOT NULL DEFAULT 'API',
    biz_cd VARCHAR(10) NULL,
    prog_desc VARCHAR(500) NULL,
    btn_codes VARCHAR(100) NULL,
    batch_job_id VARCHAR(100) NULL,
    batch_cron VARCHAR(50) NULL,
    batch_desc VARCHAR(200) NULL,
    manual_run_yn CHAR(1) NOT NULL DEFAULT 'N',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_prog PRIMARY KEY (prog_id),
    CONSTRAINT uk_tb_prog_code UNIQUE (sys_id, prog_code),
    CONSTRAINT ck_prog_type CHECK (prog_type_cd IN ('SCR','API','BAT')),
    CONSTRAINT ck_prog_manual CHECK (manual_run_yn IN ('Y','N'))
);

CREATE TABLE tb_prog_api_map (
    map_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    prog_id BIGINT NOT NULL,
    http_method VARCHAR(10) NOT NULL,
    api_path VARCHAR(200) NOT NULL,
    action_cd VARCHAR(20) NOT NULL,
    audit_yn CHAR(1) NOT NULL DEFAULT 'N',
    sort_no INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_prog_api_map PRIMARY KEY (map_id),
    CONSTRAINT ck_prog_api_map_audit CHECK (audit_yn IN ('Y','N')),
    CONSTRAINT ck_prog_api_map_action CHECK (action_cd IN ('READ','CREATE','UPDATE','DELETE','EXCEL')),
    CONSTRAINT ck_prog_api_map_method CHECK (http_method IN ('GET','POST','PUT','PATCH','DELETE'))
);

CREATE TABLE tb_author_menu (
    author_menu_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    author_grp_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    inquire_yn CHAR(1) NOT NULL DEFAULT 'Y',
    create_yn CHAR(1) NOT NULL DEFAULT 'N',
    update_yn CHAR(1) NOT NULL DEFAULT 'N',
    delete_yn CHAR(1) NOT NULL DEFAULT 'N',
    export_yn CHAR(1) NOT NULL DEFAULT 'N',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_author_menu PRIMARY KEY (author_menu_id),
    CONSTRAINT uk_tb_author_menu UNIQUE (author_grp_id, menu_id)
);

CREATE TABLE tb_author_prog (
    author_prog_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    author_grp_id BIGINT NOT NULL,
    prog_id BIGINT NOT NULL,
    access_yn CHAR(1) NOT NULL DEFAULT 'N',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_author_prog PRIMARY KEY (author_prog_id),
    CONSTRAINT uk_tb_author_prog UNIQUE (author_grp_id, prog_id)
);

CREATE TABLE tb_menu_prog (
    menu_prog_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    menu_id BIGINT NOT NULL,
    prog_id BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_menu_prog PRIMARY KEY (menu_prog_id),
    CONSTRAINT uk_tb_menu_prog UNIQUE (menu_id, prog_id)
);

CREATE TABLE tb_cmmn_code_grp (
    code_grp_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    code_grp_code VARCHAR(30) NOT NULL,
    code_grp_nm VARCHAR(100) NOT NULL,
    code_grp_desc VARCHAR(500) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    attr_1_nm VARCHAR(50) NULL,
    attr_2_nm VARCHAR(50) NULL,
    attr_3_nm VARCHAR(50) NULL,
    attr_4_nm VARCHAR(50) NULL,
    attr_5_nm VARCHAR(50) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    sys_type_code VARCHAR(20) NULL,
    CONSTRAINT pk_tb_cmmn_code_grp PRIMARY KEY (code_grp_id),
    CONSTRAINT uk_tb_cmmn_code_grp UNIQUE (sys_id, code_grp_code)
);

CREATE TABLE tb_cmmn_code (
    cmmn_code_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    code_grp_id BIGINT NOT NULL,
    code_val VARCHAR(30) NOT NULL,
    code_nm VARCHAR(100) NOT NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    attr_1 VARCHAR(100) NULL,
    attr_2 VARCHAR(100) NULL,
    attr_3 VARCHAR(100) NULL,
    attr_4 VARCHAR(100) NULL,
    attr_5 VARCHAR(100) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    valid_from DATE NOT NULL DEFAULT '1900-01-01',
    valid_to DATE NOT NULL DEFAULT '9999-12-31',
    CONSTRAINT pk_tb_cmmn_code PRIMARY KEY (cmmn_code_id),
    CONSTRAINT uk_tb_cmmn_code UNIQUE (code_grp_id, code_val)
);

CREATE TABLE tb_uom_position_standard (
    cmmn_code_id BIGINT NOT NULL,
    code_eng_nm VARCHAR(100) NULL,
    parent_code_id BIGINT NULL,
    valid_from DATE NOT NULL,
    valid_to DATE NULL,
    apply_status_code VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    remark VARCHAR(500) NULL,
    updated_reason VARCHAR(500) NOT NULL,
    version BIGINT NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_uom_position_standard PRIMARY KEY (cmmn_code_id),
    CONSTRAINT ck_tb_uom_position_standard_status CHECK (apply_status_code IN ('DRAFT', 'PLANNED', 'ACTIVE', 'ENDED')),
    CONSTRAINT ck_tb_uom_position_standard_period CHECK (valid_to IS NULL OR valid_to >= valid_from)
);

CREATE TABLE tb_uom_position_standard_sys (
    cmmn_code_id BIGINT NOT NULL,
    sys_id BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_uom_position_standard_sys PRIMARY KEY (cmmn_code_id, sys_id)
);

CREATE TABLE tb_uom_position_standard_his (
    history_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    cmmn_code_id BIGINT NULL,
    category_code VARCHAR(20) NOT NULL,
    code_val VARCHAR(30) NOT NULL,
    action_code VARCHAR(20) NOT NULL,
    change_reason VARCHAR(500) NOT NULL,
    before_data TEXT NULL,
    after_data TEXT NULL,
    changed_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    changed_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_uom_position_standard_his PRIMARY KEY (history_id)
);

CREATE TABLE tb_cmmn_msg (
    cmmn_msg_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    msg_code VARCHAR(50) NOT NULL,
    lang_code VARCHAR(10) NOT NULL DEFAULT 'ko',
    msg_cntnt VARCHAR(500) NOT NULL,
    msg_type_code VARCHAR(20) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_cmmn_msg PRIMARY KEY (cmmn_msg_id),
    CONSTRAINT uk_tb_cmmn_msg UNIQUE (sys_id, msg_code, lang_code)
);

CREATE TABLE tb_file_policy (
    file_policy_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    policy_code VARCHAR(30) NOT NULL,
    policy_nm VARCHAR(100) NOT NULL,
    max_file_size_bytes BIGINT NOT NULL DEFAULT 10485760,
    max_file_count INT NOT NULL DEFAULT 10,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_file_policy PRIMARY KEY (file_policy_id),
    CONSTRAINT uk_tb_file_policy_code UNIQUE (sys_id, policy_code)
);

CREATE TABLE tb_file_grp (
    file_grp_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    ref_type VARCHAR(50) NOT NULL,
    ref_id VARCHAR(100) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_file_grp PRIMARY KEY (file_grp_id)
);

CREATE TABLE tb_file (
    file_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    file_grp_id BIGINT NOT NULL,
    file_sort_ordr INT NOT NULL DEFAULT 1,
    orgnl_file_nm VARCHAR(255) NOT NULL,
    srvr_file_nm VARCHAR(255) NOT NULL,
    storage_provider VARCHAR(30) NOT NULL DEFAULT 'LOCAL',
    storage_key VARCHAR(500) NOT NULL,
    file_path VARCHAR(500) NULL,
    file_sz_cnt BIGINT NOT NULL,
    file_extn VARCHAR(10) NOT NULL,
    mime_type VARCHAR(100) NULL,
    sha256_hash CHAR(64) NULL,
    file_status_code VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    del_yn CHAR(1) NOT NULL DEFAULT 'N',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    scan_status_code VARCHAR(20) NOT NULL DEFAULT 'NONE',
    thumb_path VARCHAR(500) NULL,
    dwn_cnt INT NOT NULL DEFAULT 0,
    dwn_hist_json TEXT NULL,
    CONSTRAINT pk_tb_file PRIMARY KEY (file_id)
);

CREATE TABLE tb_ntcn_tmpl (
    ntcn_tmpl_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    tmpl_code VARCHAR(30) NOT NULL,
    tmpl_nm VARCHAR(100) NOT NULL,
    send_type_code VARCHAR(20) NOT NULL,
    lang_code VARCHAR(10) NOT NULL DEFAULT 'ko',
    subject_tmpl VARCHAR(255) NULL,
    tmpl_cntnt TEXT NOT NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    urgent_yn CHAR(1) NOT NULL DEFAULT 'N',
    biz_cat_code VARCHAR(20) NULL,
    link_url_pat VARCHAR(200) NULL,
    channel_body_json TEXT NULL,
    CONSTRAINT pk_tb_ntcn_tmpl PRIMARY KEY (ntcn_tmpl_id),
    CONSTRAINT uk_tb_ntcn_tmpl_code UNIQUE (tmpl_code, lang_code)
);

CREATE TABLE tb_ntcn_his (
    ntcn_his_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    ntcn_tmpl_id BIGINT NULL,
    receiver_id BIGINT NULL,
    receiver_addr VARCHAR(255) NOT NULL,
    send_type_code VARCHAR(20) NOT NULL,
    send_status_code VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    subject_snapshot VARCHAR(255) NULL,
    content_snapshot TEXT NULL,
    request_id VARCHAR(64) NULL,
    sent_at DATETIME(3) NULL,
    err_desc VARCHAR(500) NULL,
    category_code VARCHAR(20) NULL,
    link_path VARCHAR(200) NULL,
    read_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    ref_doc_id VARCHAR(30) NULL,
    CONSTRAINT pk_tb_ntcn_his PRIMARY KEY (ntcn_his_id)
);

CREATE TABLE tb_sys_log (
    log_seq BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NULL,
    log_cat_cd VARCHAR(20) NOT NULL DEFAULT 'ERR',
    log_type_code VARCHAR(20) NOT NULL,
    user_id BIGINT NULL,
    login_id VARCHAR(50) NULL,
    menu_id BIGINT NULL,
    target_type VARCHAR(50) NULL,
    target_id VARCHAR(100) NULL,
    purpose_desc VARCHAR(255) NULL,
    result_code VARCHAR(20) NULL,
    trace_id VARCHAR(64) NULL,
    error_code VARCHAR(50) NULL,
    exception_class VARCHAR(255) NULL,
    req_url VARCHAR(255) NULL,
    http_method VARCHAR(10) NULL,
    http_status INT NULL,
    elapsed_ms BIGINT NULL,
    connect_ip VARCHAR(45) NULL,
    user_agent VARCHAR(500) NULL,
    log_cntnt TEXT NULL,
    process_status_code VARCHAR(20) NULL,
    process_memo VARCHAR(1000) NULL,
    action_version BIGINT NOT NULL DEFAULT 0,
    parent_log_seq BIGINT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_sys_log PRIMARY KEY (log_seq),
    CONSTRAINT uk_sys_log_action_version UNIQUE (parent_log_seq, action_version),
    CONSTRAINT ck_sys_log_cat CHECK (log_cat_cd IN ('ACCESS','PII','ERR','AUDIT','DEV_TRACE'))
);

CREATE TABLE tb_user_author_his (
    user_author_his_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    sys_id BIGINT NULL,
    author_grp_id BIGINT NULL,
    user_author_id BIGINT NULL,
    action_code VARCHAR(20) NOT NULL,
    valid_from DATE NULL,
    valid_to DATE NULL,
    prev_valid_from DATE NULL,
    prev_valid_to DATE NULL,
    change_reason VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_user_author_his PRIMARY KEY (user_author_his_id)
);

CREATE TABLE tb_user_group (
    user_group_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    group_code VARCHAR(30) NOT NULL,
    group_nm VARCHAR(100) NOT NULL,
    group_type_code VARCHAR(20) NOT NULL,
    parent_group_id BIGINT NULL,
    group_desc VARCHAR(500) NULL,
    valid_from DATE NULL,
    valid_to DATE NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    biz_div_code VARCHAR(30) NULL,
    sync_rule_json TEXT NULL,
    last_sync_at DATETIME(3) NULL,
    version INT NOT NULL DEFAULT 0,
    CONSTRAINT pk_tb_user_group PRIMARY KEY (user_group_id),
    CONSTRAINT uk_tb_user_group_code UNIQUE (group_code)
);

CREATE TABLE tb_user_group_member (
    user_group_member_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    group_role_code VARCHAR(20) NULL,
    valid_from DATE NULL,
    valid_to DATE NULL,
    change_reason VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    join_type_code VARCHAR(10) NOT NULL DEFAULT 'MAN',
    join_reason VARCHAR(200) NULL,
    CONSTRAINT pk_tb_user_group_member PRIMARY KEY (user_group_member_id)
);

CREATE TABLE tb_user_group_auth (
    user_group_auth_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_group_id BIGINT NOT NULL,
    author_grp_id BIGINT NOT NULL,
    data_scope_code VARCHAR(20) NULL,
    valid_from DATE NULL,
    valid_to DATE NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_user_group_auth PRIMARY KEY (user_group_auth_id)
);

CREATE TABLE tb_file_policy_ext (
    file_policy_ext_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    file_policy_id BIGINT NOT NULL,
    file_extn VARCHAR(10) NOT NULL,
    mime_type VARCHAR(100) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_file_policy_ext PRIMARY KEY (file_policy_ext_id),
    CONSTRAINT uk_tb_file_policy_ext UNIQUE (file_policy_id, file_extn)
);

CREATE TABLE tb_board (
    board_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    board_code VARCHAR(30) NOT NULL,
    board_nm VARCHAR(100) NOT NULL,
    board_desc VARCHAR(500) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    board_type_code VARCHAR(20) NOT NULL DEFAULT 'GENERAL',
    read_role_code VARCHAR(20) NULL,
    write_role_code VARCHAR(20) NULL,
    top_pin_yn CHAR(1) NOT NULL DEFAULT 'N',
    cmt_use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    atch_use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    sort_ordr INT NOT NULL DEFAULT 0,
    scope_type_code VARCHAR(15) NOT NULL DEFAULT 'ALL',
    owner_dept_id BIGINT NULL,
    approval_yn CHAR(1) NOT NULL DEFAULT 'N',
    file_biz_type VARCHAR(30) NULL,
    anon_yn CHAR(1) NOT NULL DEFAULT 'N',
    secret_allow_yn CHAR(1) NOT NULL DEFAULT 'N',
    pin_max INT NULL,
    new_days INT NOT NULL DEFAULT 3,
    category_grp_code VARCHAR(50) NULL,
    category_req_yn CHAR(1) NOT NULL DEFAULT 'N',
    tpl_title VARCHAR(250) NULL,
    tpl_body TEXT NULL,
    CONSTRAINT pk_tb_board PRIMARY KEY (board_id),
    CONSTRAINT uk_tb_board_code UNIQUE (sys_id, board_code)
);

CREATE TABLE tb_board_post (
    post_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    board_id BIGINT NOT NULL,
    post_title VARCHAR(200) NOT NULL,
    post_cntnt TEXT NOT NULL,
    author_id BIGINT NOT NULL,
    view_cnt INT NOT NULL DEFAULT 0,
    comment_cnt INT NOT NULL DEFAULT 0,
    post_status_code VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    scope_code VARCHAR(15) NOT NULL DEFAULT 'ALL',
    target_dept_id BIGINT NULL,
    cat_nm VARCHAR(50) NULL,
    top_yn CHAR(1) NOT NULL DEFAULT 'N',
    urgent_yn CHAR(1) NOT NULL DEFAULT 'N',
    post_start_date DATE NULL,
    post_end_date DATE NULL,
    file_grp_id BIGINT NULL,
    meta_json TEXT NULL,
    capacity_cnt INT NULL,
    prev_status_code VARCHAR(20) NULL,
    mod_reason VARCHAR(500) NULL,
    mod_by VARCHAR(50) NULL,
    mod_at DATETIME(3) NULL,
    anon_yn CHAR(1) NOT NULL DEFAULT 'N',
    secret_yn CHAR(1) NOT NULL DEFAULT 'N',
    comment_yn CHAR(1) NOT NULL DEFAULT 'Y',
    CONSTRAINT ck_board_post_portal CHECK (secret_yn IN ('Y', 'N') AND comment_yn IN ('Y', 'N')),
    CONSTRAINT pk_tb_board_post PRIMARY KEY (post_id)
);

CREATE TABLE tb_board_comment (
    comment_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    post_id BIGINT NOT NULL,
    author_id BIGINT NOT NULL,
    comment_cntnt VARCHAR(1000) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    hide_yn CHAR(1) NOT NULL DEFAULT 'N',
    mod_reason VARCHAR(500) NULL,
    mod_by VARCHAR(50) NULL,
    mod_at DATETIME(3) NULL,
    parent_comment_id BIGINT NULL,
    anon_yn CHAR(1) NOT NULL DEFAULT 'N',
    CONSTRAINT ck_board_comment_anon CHECK (anon_yn IN ('Y', 'N')),
    CONSTRAINT pk_tb_board_comment PRIMARY KEY (comment_id)
);
CREATE TABLE tb_board_post_like (
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_tb_board_post_like PRIMARY KEY (post_id, user_id)
);
CREATE TABLE tb_board_post_read (
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    last_read_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_tb_board_post_read PRIMARY KEY (post_id, user_id)
);

CREATE TABLE tb_board_author (
    board_id BIGINT NOT NULL,
    author_grp_id BIGINT NOT NULL,
    read_yn CHAR(1) NOT NULL DEFAULT 'Y',
    write_yn CHAR(1) NOT NULL DEFAULT 'N',
    comment_yn CHAR(1) NOT NULL DEFAULT 'N',
    manage_yn CHAR(1) NOT NULL DEFAULT 'N',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_board_author PRIMARY KEY (board_id, author_grp_id),
    CONSTRAINT ck_board_author_yn CHECK (read_yn IN ('Y', 'N') AND write_yn IN ('Y', 'N') AND comment_yn IN ('Y', 'N') AND manage_yn IN ('Y', 'N'))
);

CREATE TABLE tb_personal_schedule (
    schedule_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    kind VARCHAR(10) NOT NULL,
    title VARCHAR(100) NOT NULL,
    schedule_date DATE NOT NULL,
    schedule_time VARCHAR(5) NULL,
    memo VARCHAR(500) NULL,
    done_yn CHAR(1) NOT NULL DEFAULT 'N',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    dept_id BIGINT NULL,
    rsv_id BIGINT NULL,
    CONSTRAINT pk_tb_personal_schedule PRIMARY KEY (schedule_id),
    CONSTRAINT ck_personal_schedule_kind CHECK (kind IN ('EVENT', 'TODO')),
    CONSTRAINT ck_personal_schedule_done CHECK (done_yn IN ('Y', 'N'))
);

CREATE TABLE tb_biz_calendar (
    cal_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    cal_type_code VARCHAR(20) NOT NULL,
    cal_nm VARCHAR(100) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    repeat_yn CHAR(1) NOT NULL DEFAULT 'N',
    remark VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_biz_calendar PRIMARY KEY (cal_id)
);

CREATE TABLE tb_category (
    category_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    category_code VARCHAR(30) NOT NULL,
    parent_category_id BIGINT NULL,
    category_nm VARCHAR(100) NOT NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_category PRIMARY KEY (category_id),
    CONSTRAINT uk_tb_category_code UNIQUE (sys_id, category_code)
);

CREATE TABLE tb_batch_job (
    job_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    job_name VARCHAR(50) NOT NULL,
    cron_expr VARCHAR(50) NULL,
    job_desc VARCHAR(200) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    last_run_at DATETIME(3) NULL,
    last_result_code VARCHAR(20) NOT NULL DEFAULT 'NONE',
    run_requested_at DATETIME(3) NULL,
    job_nm VARCHAR(150) NULL,
    biz_group_code VARCHAR(30) NOT NULL DEFAULT 'ETC',
    manual_run_yn CHAR(1) NOT NULL DEFAULT 'Y',
    param_schema_json VARCHAR(1000) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_batch_job PRIMARY KEY (job_id),
    CONSTRAINT uk_tb_batch_job_name UNIQUE (sys_id, job_name),
    CONSTRAINT ck_batch_job_manual_yn CHECK (manual_run_yn IN ('Y', 'N'))
);

CREATE TABLE tb_user_transfer (
    transfer_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    transfer_type_code VARCHAR(20) NOT NULL,
    effective_date DATE NOT NULL,
    from_dept_id BIGINT NULL,
    to_dept_id BIGINT NULL,
    from_pos_nm VARCHAR(50) NULL,
    to_pos_nm VARCHAR(50) NULL,
    transfer_status_code VARCHAR(20) NOT NULL DEFAULT 'DONE',
    appt_no VARCHAR(20) NULL,
    from_position_code VARCHAR(20) NULL,
    to_position_code VARCHAR(20) NULL,
    from_duty_code VARCHAR(20) NULL,
    to_duty_code VARCHAR(20) NULL,
    main_yn CHAR(1) NOT NULL DEFAULT 'Y',
    conc_end_date DATE NULL,
    after_user_status VARCHAR(20) NULL,
    conc_id BIGINT NULL,
    src_type_code VARCHAR(20) NOT NULL DEFAULT 'LOCAL',
    source_appointment_id VARCHAR(128) NULL,
    source_version VARCHAR(50) NULL,
    doc_no VARCHAR(50) NULL,
    reason VARCHAR(500) NULL,
    cancel_reason VARCHAR(500) NULL,
    fail_reason VARCHAR(500) NULL,
    applied_at DATETIME(3) NULL,
    applied_by VARCHAR(50) NULL,
    version INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_user_transfer PRIMARY KEY (transfer_id),
    CONSTRAINT uk_tb_user_transfer_no UNIQUE (appt_no),
    CONSTRAINT uk_tb_user_transfer_source UNIQUE (src_type_code, source_appointment_id),
    CONSTRAINT ck_tb_user_transfer_main_yn CHECK (main_yn IN ('Y', 'N')),
    CONSTRAINT ck_tb_user_transfer_status CHECK (transfer_status_code IN ('PLANNED', 'DONE', 'CANCELED', 'FAILED'))
);

CREATE TABLE tb_master_change_his (
    change_his_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    target_code VARCHAR(20) NOT NULL,
    target_key VARCHAR(100) NOT NULL,
    target_nm VARCHAR(100) NULL,
    ref_id BIGINT NULL,
    action_code VARCHAR(20) NOT NULL,
    before_val VARCHAR(500) NULL,
    after_val VARCHAR(500) NULL,
    change_reason VARCHAR(500) NULL,
    connect_ip VARCHAR(45) NULL,
    restored_yn CHAR(1) NOT NULL DEFAULT 'N',
    restored_at DATETIME(3) NULL,
    restored_by VARCHAR(50) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_master_change_his PRIMARY KEY (change_his_id)
);

CREATE TABLE tb_ops_check (
    check_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    check_code VARCHAR(50) NOT NULL,
    check_nm VARCHAR(100) NOT NULL,
    check_type_code VARCHAR(20) NOT NULL,
    schedule_desc VARCHAR(100) NULL,
    last_run_at DATETIME(3) NULL,
    last_result_code VARCHAR(20) NOT NULL DEFAULT 'NONE',
    last_detail VARCHAR(500) NULL,
    run_requested_at DATETIME(3) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_ops_check PRIMARY KEY (check_id),
    CONSTRAINT uk_tb_ops_check_code UNIQUE (sys_id, check_code)
);

CREATE TABLE tb_notice (
    notice_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    category_nm VARCHAR(30) NOT NULL,
    notice_title VARCHAR(100) NOT NULL,
    notice_cntnt TEXT NOT NULL,
    pin_yn CHAR(1) NOT NULL DEFAULT 'N',
    notice_status_code VARCHAR(20) NOT NULL DEFAULT 'PUBLISHED',
    view_cnt INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    scope_code VARCHAR(15) NOT NULL DEFAULT 'ALL',
    target_dept_id BIGINT NULL,
    urgent_yn CHAR(1) NOT NULL DEFAULT 'N',
    post_start_date DATE NULL,
    post_end_date DATE NULL,
    file_grp_id BIGINT NULL,
    publish_from DATETIME(3) NULL,
    publish_to DATETIME(3) NULL,
    pin_ordr INT NULL,
    pin_to DATETIME(3) NULL,
    notify_yn CHAR(1) NOT NULL DEFAULT 'N',
    notified_at DATETIME(3) NULL,
    prev_status_code VARCHAR(20) NULL,
    mod_reason VARCHAR(500) NULL,
    post_dept_id BIGINT NULL,
    CONSTRAINT pk_tb_notice PRIMARY KEY (notice_id)
);

CREATE TABLE tb_notice_target (
    notice_id BIGINT NOT NULL,
    dept_id BIGINT NOT NULL,
    include_sub_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_notice_target PRIMARY KEY (notice_id, dept_id),
    CONSTRAINT ck_notice_target_yn CHECK (include_sub_yn IN ('Y', 'N'))
);

CREATE TABLE tb_notice_read (
    notice_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    first_read_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    last_read_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    read_cnt INT NOT NULL DEFAULT 1,
    CONSTRAINT pk_tb_notice_read PRIMARY KEY (notice_id, user_id)
);

CREATE TABLE tb_aprv_doc (
    aprv_doc_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    aprv_type_code VARCHAR(20) NOT NULL,
    resource_type VARCHAR(50) NULL,
    resource_id VARCHAR(100) NULL,
    title VARCHAR(100) NOT NULL,
    content TEXT NOT NULL,
    urgent_yn CHAR(1) NOT NULL DEFAULT 'N',
    status_code VARCHAR(20) NOT NULL,
    drafter_id BIGINT NOT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    form_id BIGINT NULL,
    doc_no VARCHAR(40) NULL,
    draft_dept_id BIGINT NULL,
    file_grp_id BIGINT NULL,
    draft_dt DATETIME(3) NULL,
    comp_dt DATETIME(3) NULL,
    form_data_json TEXT NULL,
    curr_step_no SMALLINT NOT NULL DEFAULT 0,
    tot_step_cnt SMALLINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_tb_aprv_doc PRIMARY KEY (aprv_doc_id),
    CONSTRAINT uk_aprv_doc_no UNIQUE (doc_no),
    CONSTRAINT ck_tb_aprv_doc_urgent CHECK (urgent_yn IN ('Y', 'N')),
    CONSTRAINT ck_tb_aprv_doc_status CHECK (status_code IN ('DRAFT', 'PROGRESS', 'APPROVED', 'REJECTED', 'CANCEL'))
);

CREATE TABLE tb_aprv_line (
    aprv_line_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    aprv_doc_id BIGINT NOT NULL,
    approver_id BIGINT NOT NULL,
    step_no SMALLINT NOT NULL,
    decision_code VARCHAR(20) NULL,
    decision_comment VARCHAR(500) NULL,
    decided_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    appr_stat_code VARCHAR(15) NOT NULL DEFAULT 'READY',
    proxy_yn CHAR(1) NOT NULL DEFAULT 'N',
    delegate_yn CHAR(1) NOT NULL DEFAULT 'N',
    read_yn CHAR(1) NOT NULL DEFAULT 'N',
    appr_type_code VARCHAR(15) NOT NULL DEFAULT 'APPR',
    act_user_id BIGINT NULL,
    appr_dept_nm VARCHAR(100) NULL,
    appr_pos_nm VARCHAR(50) NULL,
    CONSTRAINT pk_tb_aprv_line PRIMARY KEY (aprv_line_id),
    CONSTRAINT uk_tb_aprv_line_step UNIQUE (aprv_doc_id, step_no),
    CONSTRAINT uk_tb_aprv_line_user UNIQUE (aprv_doc_id, approver_id),
    CONSTRAINT ck_tb_aprv_line_decision CHECK (decision_code IS NULL OR decision_code IN ('APPROVE', 'REJECT'))
);

CREATE TABLE tb_user_leave (
    leave_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    leave_type_code VARCHAR(20) NOT NULL,
    reason_code VARCHAR(30) NULL,
    reason_dtl VARCHAR(500) NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    decided_at DATETIME(3) NULL,
    decided_by VARCHAR(50) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_user_leave PRIMARY KEY (leave_id),
    CONSTRAINT ck_tb_user_leave_type CHECK (leave_type_code IN ('LEAVE', 'RETURN', 'RESIGN')),
    CONSTRAINT ck_tb_user_leave_status CHECK (status_code IN ('REQUESTED', 'APPROVED', 'REJECTED', 'CANCELED'))
);

CREATE TABLE tb_doc_document (
    doc_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    owner_id BIGINT NOT NULL,
    original_name VARCHAR(100) NOT NULL,
    storage_key VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    mime_type VARCHAR(100) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    scope_code VARCHAR(10) NOT NULL DEFAULT 'MY',
    dept_id BIGINT NULL,
    file_grp_id BIGINT NULL,
    folder_path VARCHAR(200) NULL,
    tag_txt VARCHAR(300) NULL,
    sec_grade_code VARCHAR(15) NOT NULL DEFAULT 'NORMAL',
    share_json TEXT NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    CONSTRAINT pk_doc_document PRIMARY KEY (doc_id),
    CONSTRAINT uk_doc_owner_name UNIQUE (owner_id, original_name),
    CONSTRAINT uk_doc_storage_key UNIQUE (storage_key),
    CONSTRAINT ck_doc_size CHECK (file_size > 0 AND file_size <= 10485760)
);

CREATE TABLE tb_doc_share (
    doc_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    permission_code VARCHAR(4) NOT NULL,
    expires_on DATE NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_doc_share PRIMARY KEY (doc_id, user_id),
    CONSTRAINT ck_doc_share_permission CHECK (permission_code IN ('READ','EDIT','DOWNLOAD'))
);

CREATE TABLE tb_attendance (
    attendance_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    work_date DATE NOT NULL,
    check_in_at DATETIME(3) NOT NULL,
    check_out_at DATETIME(3) NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    base_min INT NOT NULL DEFAULT 0,
    ext_min INT NOT NULL DEFAULT 0,
    remark VARCHAR(200) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    in_ip VARCHAR(45) NULL,
    out_ip VARCHAR(45) NULL,
    CONSTRAINT pk_tb_attendance PRIMARY KEY (attendance_id),
    CONSTRAINT uk_attendance_user_date UNIQUE (user_id, work_date),
    CONSTRAINT ck_attendance_status CHECK (status_code IN ('NORMAL', 'LATE', 'EARLY_LEAVE', 'OVERTIME', 'OUTSIDE'))
);

CREATE TABLE tb_leave_balance (
    balance_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    leave_year SMALLINT NOT NULL,
    total_days DECIMAL(4,1) NOT NULL,
    used_days DECIMAL(4,1) NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_leave_balance PRIMARY KEY (balance_id),
    CONSTRAINT uk_leave_balance_user_year UNIQUE (user_id, leave_year),
    CONSTRAINT ck_leave_balance_days CHECK (total_days >= 0 AND used_days >= 0 AND used_days <= total_days)
);

CREATE TABLE tb_leave_request (
    leave_req_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    rec_type_code VARCHAR(15) NOT NULL DEFAULT 'LEAVE',
    leave_type_code VARCHAR(20) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    start_hm CHAR(4) NULL,
    end_hm CHAR(4) NULL,
    leave_days DECIMAL(4,1) NOT NULL,
    req_qty DECIMAL(5,1) NULL,
    place_txt VARCHAR(200) NULL,
    aprv_doc_id BIGINT NULL,
    reason VARCHAR(500) NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    decided_by VARCHAR(50) NULL,
    decided_at DATETIME(3) NULL,
    decision_comment VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_leave_request PRIMARY KEY (leave_req_id),
    CONSTRAINT ck_leave_request_type CHECK (leave_type_code IN ('ANNUAL', 'HALF_AM', 'HALF_PM', 'OT_WEEK', 'OT_HOLI', 'OUT_DAY')),
    CONSTRAINT ck_leave_request_rec CHECK (rec_type_code IN ('LEAVE', 'OVERTIME', 'OUTSIDE')),
    CONSTRAINT ck_leave_request_status CHECK (status_code IN ('REQUESTED', 'APPROVED', 'REJECTED', 'CANCELED')),
    CONSTRAINT ck_leave_request_period CHECK (start_date <= end_date AND leave_days >= 0 AND (rec_type_code <> 'LEAVE' OR leave_days > 0))
);

CREATE TABLE tb_std_domain (
    domain_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    domain_name VARCHAR(100) NOT NULL,
    data_type VARCHAR(30) NOT NULL,
    data_length INT NULL,
    decimal_len INT NULL,
    description VARCHAR(500) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    dom_grp_code VARCHAR(20) NULL,
    CONSTRAINT pk_tb_std_domain PRIMARY KEY (domain_id),
    CONSTRAINT uk_std_domain_name UNIQUE (domain_name),
    CONSTRAINT ck_std_domain_use CHECK (use_yn IN ('Y', 'N'))
);

CREATE TABLE tb_std_word (
    word_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    word_name VARCHAR(50) NOT NULL,
    word_eng VARCHAR(100) NOT NULL,
    abbr VARCHAR(30) NOT NULL,
    description VARCHAR(500) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_std_word PRIMARY KEY (word_id),
    CONSTRAINT uk_std_word_name UNIQUE (word_name),
    CONSTRAINT uk_std_word_abbr UNIQUE (abbr),
    CONSTRAINT ck_std_word_use CHECK (use_yn IN ('Y', 'N'))
);

CREATE TABLE tb_std_term (
    term_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    term_name VARCHAR(100) NOT NULL,
    term_eng VARCHAR(100) NOT NULL,
    domain_id BIGINT NOT NULL,
    description VARCHAR(500) NULL,
    usage_note VARCHAR(500) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_std_term PRIMARY KEY (term_id),
    CONSTRAINT uk_std_term_name UNIQUE (term_name),
    CONSTRAINT uk_std_term_eng UNIQUE (term_eng),
    CONSTRAINT ck_std_term_use CHECK (use_yn IN ('Y', 'N'))
);

CREATE TABLE tb_std_term_word (
    term_id BIGINT NOT NULL,
    word_id BIGINT NOT NULL,
    word_seq INT NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    CONSTRAINT pk_std_term_word PRIMARY KEY (term_id, word_id),
    CONSTRAINT uk_std_term_word_seq UNIQUE (term_id, word_seq),
    CONSTRAINT ck_std_term_word_seq CHECK (word_seq > 0)
);

CREATE TABLE tb_std_request (
    req_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    requester_id BIGINT NOT NULL,
    req_type_code VARCHAR(10) NOT NULL,
    req_name VARCHAR(100) NOT NULL,
    req_eng VARCHAR(100) NULL,
    domain_id BIGINT NULL,
    data_type VARCHAR(30) NULL,
    data_length INT NULL,
    decimal_len INT NULL,
    description VARCHAR(500) NOT NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    review_comment VARCHAR(500) NULL,
    reviewed_by VARCHAR(50) NULL,
    reviewed_at DATETIME(3) NULL,
    applied_term_id BIGINT NULL,
    assignee_id BIGINT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_std_request PRIMARY KEY (req_id),
    CONSTRAINT ck_std_request_type CHECK (req_type_code IN ('TERM', 'DOMAIN')),
    CONSTRAINT ck_std_request_status CHECK (status_code IN ('REQUESTED', 'SUPPLEMENT', 'APPROVED', 'REJECTED'))
);

CREATE TABLE tb_dev_doc (
    doc_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    doc_type_code VARCHAR(10) NOT NULL,
    doc_code VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(500) NULL,
    content VARCHAR(4000) NULL,
    screen_code VARCHAR(50) NULL,
    api_path VARCHAR(200) NULL,
    source_path VARCHAR(300) NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_dev_doc PRIMARY KEY (doc_id),
    CONSTRAINT uk_dev_doc_type_code UNIQUE (doc_type_code, doc_code),
    CONSTRAINT ck_dev_doc_type CHECK (doc_type_code IN ('FUNC', 'IF', 'UI_KIT', 'GUIDE')),
    CONSTRAINT ck_dev_doc_use CHECK (use_yn IN ('Y', 'N'))
);

CREATE TABLE tb_dev_task (
    task_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    assignee_id BIGINT NOT NULL,
    task_type_code VARCHAR(20) NOT NULL,
    title VARCHAR(200) NOT NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'TODO',
    due_date DATE NULL,
    ref_note VARCHAR(300) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    menu_id BIGINT NULL,
    CONSTRAINT pk_tb_dev_task PRIMARY KEY (task_id),
    CONSTRAINT ck_dev_task_type CHECK (task_type_code IN ('TASK', 'DEFECT', 'PR_REVIEW', 'STD_SUPPLEMENT')),
    CONSTRAINT ck_dev_task_status CHECK (status_code IN ('TODO', 'IN_PROGRESS', 'DONE'))
);

CREATE TABLE tb_dev_milestone (
    ms_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    project_name VARCHAR(100) NOT NULL,
    ms_type_code VARCHAR(20) NOT NULL,
    title VARCHAR(200) NOT NULL,
    ms_date DATE NOT NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    start_date DATE NULL,
    end_date DATE NULL,
    ms_desc VARCHAR(500) NULL,
    CONSTRAINT pk_tb_dev_milestone PRIMARY KEY (ms_id),
    CONSTRAINT ck_dev_ms_type CHECK (ms_type_code IN ('DEV_DONE', 'INTEGRATION_TEST', 'REVIEW', 'DEPLOY')),
    CONSTRAINT ck_dev_ms_status CHECK (status_code IN ('PLANNED', 'DONE'))
);

CREATE TABLE tb_dev_build (
    build_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    project_name VARCHAR(100) NOT NULL,
    build_no VARCHAR(30) NOT NULL,
    status_code VARCHAR(20) NOT NULL,
    finished_at DATETIME(3) NULL,
    detail VARCHAR(300) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    env_code VARCHAR(10) NOT NULL DEFAULT 'DEV',
    branch_nm VARCHAR(100) NULL,
    commit_sha VARCHAR(64) NULL,
    CONSTRAINT pk_tb_dev_build PRIMARY KEY (build_id),
    CONSTRAINT ck_dev_build_status CHECK (status_code IN ('SUCCESS', 'FAILED', 'RUNNING'))
);

CREATE TABLE tb_user_concurrent_post (
    conc_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    dept_id BIGINT NOT NULL,
    duty_code VARCHAR(30) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    remark VARCHAR(300) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_user_concurrent_post PRIMARY KEY (conc_id),
    CONSTRAINT ck_conc_post_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT ck_conc_post_period CHECK (end_date IS NULL OR start_date <= end_date)
);

CREATE TABLE tb_dept_manager (
    manager_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    dept_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    manager_type_code VARCHAR(10) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_dept_manager PRIMARY KEY (manager_id),
    CONSTRAINT ck_dept_manager_type CHECK (manager_type_code IN ('HEAD', 'DEPUTY', 'CHARGE')),
    CONSTRAINT ck_dept_manager_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT ck_dept_manager_period CHECK (end_date IS NULL OR start_date <= end_date)
);

CREATE TABLE tb_faq (
    faq_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    category_code VARCHAR(30) NOT NULL,
    question VARCHAR(200) NOT NULL,
    answer VARCHAR(4000) NOT NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    view_cnt INT NOT NULL DEFAULT 0,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_faq PRIMARY KEY (faq_id),
    CONSTRAINT ck_faq_category CHECK (category_code IN ('HR', 'GA', 'IT', 'APR', 'STD', 'SEC')),
    CONSTRAINT ck_faq_use CHECK (use_yn IN ('Y', 'N'))
);

CREATE TABLE tb_banner (
    banner_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    banner_type_code VARCHAR(10) NOT NULL,
    position_code VARCHAR(20) NOT NULL,
    title VARCHAR(100) NOT NULL,
    content VARCHAR(500) NULL,
    link_url VARCHAR(300) NULL,
    image_file_id BIGINT NULL,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_banner PRIMARY KEY (banner_id),
    CONSTRAINT ck_banner_type CHECK (banner_type_code IN ('BANNER', 'POPUP')),
    CONSTRAINT ck_banner_position CHECK (position_code IN ('HOME_TOP', 'HOME_MAIN', 'POPUP_CENTER')),
    CONSTRAINT ck_banner_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT ck_banner_period CHECK (start_date <= end_date)
);

CREATE TABLE tb_batch_run (
    run_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    job_id BIGINT NOT NULL,
    status_code VARCHAR(20) NOT NULL,
    started_at DATETIME(3) NOT NULL,
    finished_at DATETIME(3) NULL,
    message VARCHAR(500) NULL,
    retry_of_run_id BIGINT NULL,
    trigger_type_code VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
    job_params_json VARCHAR(1000) NULL,
    reason VARCHAR(500) NULL,
    trace_id VARCHAR(64) NULL,
    read_cnt INT NULL,
    write_cnt INT NULL,
    skip_cnt INT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_batch_run PRIMARY KEY (run_id),
    CONSTRAINT ck_batch_run_status CHECK (status_code IN ('SUCCESS', 'FAILED', 'RUNNING', 'RETRY_REQUESTED')),
    CONSTRAINT ck_batch_run_trigger CHECK (trigger_type_code IN ('SCHEDULE', 'MANUAL', 'RERUN'))
);

CREATE TABLE tb_svc_request (
    svc_req_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    requester_id BIGINT NOT NULL,
    svc_type_code VARCHAR(20) NOT NULL,
    title VARCHAR(100) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    result_comment VARCHAR(500) NULL,
    handled_by VARCHAR(50) NULL,
    handled_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_svc_request PRIMARY KEY (svc_req_id),
    CONSTRAINT ck_svc_request_status CHECK (status_code IN ('REQUESTED', 'IN_PROGRESS', 'COMPLETED', 'REJECTED', 'CANCELED'))
);

CREATE TABLE tb_user_favorite (
    favorite_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    user_id BIGINT NOT NULL,
    menu_id BIGINT NOT NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_user_favorite PRIMARY KEY (favorite_id),
    CONSTRAINT uk_user_favorite UNIQUE (user_id, menu_id)
);

CREATE TABLE tb_user_ntcn_setting (
    user_id BIGINT NOT NULL,
    category_code VARCHAR(20) NOT NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    web_yn CHAR(1) NOT NULL DEFAULT 'Y',
    mail_yn CHAR(1) NOT NULL DEFAULT 'Y',
    sms_yn CHAR(1) NOT NULL DEFAULT 'N',
    talk_yn CHAR(1) NOT NULL DEFAULT 'N',
    CONSTRAINT pk_tb_user_ntcn_setting PRIMARY KEY (user_id, category_code),
    CONSTRAINT ck_user_ntcn_setting_cat CHECK (category_code IN ('APPROVAL', 'LEAVE', 'SERVICE', 'NOTICE', 'BOARD')),
    CONSTRAINT ck_user_ntcn_setting_use CHECK (use_yn IN ('Y', 'N')),
    CONSTRAINT ck_user_ntcn_channels CHECK (web_yn IN ('Y','N') AND mail_yn IN ('Y','N') AND sms_yn IN ('Y','N') AND talk_yn IN ('Y','N'))
);

CREATE TABLE tb_inquiry (
    inquiry_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    requester_id BIGINT NOT NULL,
    type_code VARCHAR(20) NOT NULL,
    title VARCHAR(100) NOT NULL,
    body VARCHAR(2000) NOT NULL,
    related_screen_code VARCHAR(20) NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'RECEIVED',
    answer_body VARCHAR(2000) NULL,
    answered_at DATETIME(3) NULL,
    answered_by VARCHAR(50) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_inquiry PRIMARY KEY (inquiry_id),
    CONSTRAINT ck_tb_inquiry_type CHECK (type_code IN ('QUESTION', 'ERROR', 'IMPROVEMENT')),
    CONSTRAINT ck_tb_inquiry_status CHECK (status_code IN ('RECEIVED', 'IN_PROGRESS', 'ANSWERED', 'CLOSED', 'CANCELED')),
    CONSTRAINT ck_tb_inquiry_answer CHECK ((status_code IN ('ANSWERED', 'CLOSED') AND answer_body IS NOT NULL AND answered_at IS NOT NULL AND answered_by IS NOT NULL) OR (status_code <> 'ANSWERED' AND answer_body IS NULL AND answered_at IS NULL AND answered_by IS NULL))
);

CREATE TABLE tb_auth_request (
    auth_request_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    request_type_code VARCHAR(20) NOT NULL,
    applicant_name VARCHAR(50) NOT NULL,
    login_id VARCHAR(50) NULL,
    dept_nm VARCHAR(100) NULL,
    email VARCHAR(100) NOT NULL,
    mobile_no VARCHAR(20) NULL,
    message VARCHAR(500) NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    admin_comment VARCHAR(500) NULL,
    processed_at DATETIME(3) NULL,
    processed_by VARCHAR(50) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_auth_request PRIMARY KEY (auth_request_id),
    CONSTRAINT ck_tb_auth_request_type CHECK (request_type_code IN ('SIGNUP', 'ID_RECOVERY', 'PASSWORD_RESET')),
    CONSTRAINT ck_tb_auth_request_status CHECK (status_code IN ('REQUESTED', 'IN_PROGRESS', 'COMPLETED', 'REJECTED')),
    CONSTRAINT ck_tb_auth_request_processed CHECK ((status_code IN ('COMPLETED', 'REJECTED') AND processed_at IS NOT NULL AND processed_by IS NOT NULL) OR (status_code IN ('REQUESTED', 'IN_PROGRESS') AND processed_at IS NULL AND processed_by IS NULL))
);

CREATE TABLE tb_if_system (
    system_code VARCHAR(20) NOT NULL,
    system_name VARCHAR(100) NOT NULL,
    sync_mode VARCHAR(80) NOT NULL DEFAULT 'UNCONFIGURED',
    enabled_yn CHAR(1) NOT NULL DEFAULT 'N',
    retry_limit INT NOT NULL DEFAULT 3,
    sort_order INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL DEFAULT 'system',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL DEFAULT 'system',
    CONSTRAINT pk_tb_if_system PRIMARY KEY (system_code),
    CONSTRAINT ck_if_system_enabled CHECK (enabled_yn IN ('Y','N')),
    CONSTRAINT ck_if_system_retries CHECK (retry_limit BETWEEN 1 AND 10)
);

CREATE TABLE tb_if_run (
    run_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    system_code VARCHAR(20) NOT NULL,
    job_code VARCHAR(64) NOT NULL,
    job_name VARCHAR(100) NOT NULL,
    direction VARCHAR(10) NOT NULL,
    transaction_id VARCHAR(100) NOT NULL,
    status_code VARCHAR(20) NOT NULL,
    request_url VARCHAR(512) NULL,
    error_code VARCHAR(50) NULL,
    trace_id VARCHAR(64) NULL,
    request_payload TEXT NULL,
    response_payload TEXT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_if_run PRIMARY KEY (run_id),
    CONSTRAINT uk_if_run_transaction UNIQUE (system_code, transaction_id),
    CONSTRAINT ck_if_run_direction CHECK (direction IN ('IN','OUT')),
    CONSTRAINT ck_if_run_status CHECK (status_code IN ('SUCCESS','FAILED','PARTIAL','RETRY_REQUESTED','RUNNING','DELAYED'))
);

CREATE TABLE tb_if_record (
    record_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    run_id BIGINT NOT NULL,
    business_key VARCHAR(100) NOT NULL,
    status_code VARCHAR(20) NOT NULL,
    attempts INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_if_record PRIMARY KEY (record_id),
    CONSTRAINT uk_if_record_key UNIQUE (run_id, business_key),
    CONSTRAINT ck_if_record_status CHECK (status_code IN ('SUCCESS','FAILED','RETRY_REQUESTED','RUNNING')),
    CONSTRAINT ck_if_record_attempts CHECK (attempts >= 0)
);

CREATE TABLE tb_if_request (
    request_id VARCHAR(36) NOT NULL,
    request_spec VARCHAR(3000) NOT NULL,
    accepted_count INT NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_if_request PRIMARY KEY (request_id)
);

CREATE TABLE tb_if_command (
    command_id VARCHAR(36) NOT NULL,
    request_id VARCHAR(36) NOT NULL,
    system_code VARCHAR(20) NOT NULL,
    record_id BIGINT NULL,
    command_type VARCHAR(10) NOT NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_if_command PRIMARY KEY (command_id),
    CONSTRAINT uk_if_command_request_record UNIQUE (request_id, record_id),
    CONSTRAINT ck_if_command_status CHECK (status_code IN ('REQUESTED','RUNNING','SUCCESS','FAILED'))
);

CREATE TABLE tb_aprv_form (
    aprv_form_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    form_code VARCHAR(30) NOT NULL,
    form_nm VARCHAR(100) NOT NULL,
    aprv_type_code VARCHAR(20) NULL,
    form_desc VARCHAR(500) NULL,
    form_tmpl TEXT NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    default_line_json TEXT NULL,
    biz_link_type VARCHAR(20) NULL,
    keep_years INT NULL,
    delegate_role VARCHAR(50) NULL,
    CONSTRAINT pk_tb_aprv_form PRIMARY KEY (aprv_form_id),
    CONSTRAINT uk_aprv_form_code UNIQUE (form_code),
    CONSTRAINT ck_aprv_form_use CHECK (use_yn IN ('Y','N'))
);

CREATE TABLE tb_meet_room (
    room_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    room_code VARCHAR(30) NOT NULL,
    room_nm VARCHAR(100) NOT NULL,
    location_desc VARCHAR(200) NULL,
    capacity INT NOT NULL DEFAULT 1,
    room_meta_json TEXT NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_meet_room PRIMARY KEY (room_id),
    CONSTRAINT uk_meet_room_code UNIQUE (room_code),
    CONSTRAINT ck_meet_room_cap CHECK (capacity >= 1),
    CONSTRAINT ck_meet_room_use CHECK (use_yn IN ('Y','N'))
);

CREATE TABLE tb_meet_rsv (
    rsv_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    room_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rsv_date DATE NOT NULL,
    start_hm CHAR(4) NOT NULL,
    end_hm CHAR(4) NOT NULL,
    dept_id BIGINT NULL,
    title VARCHAR(100) NOT NULL,
    attendee_json TEXT NULL,
    memo_txt VARCHAR(1000) NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'RESERVED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_meet_rsv PRIMARY KEY (rsv_id),
    CONSTRAINT uk_meet_rsv_slot UNIQUE (room_id, rsv_date, start_hm, end_hm),
    CONSTRAINT ck_meet_rsv_time CHECK (start_hm < end_hm),
    CONSTRAINT ck_meet_rsv_status CHECK (status_code IN ('RESERVED','CANCELED','NOSHOW'))
);

CREATE TABLE tb_survey_event_rsp (
    rsp_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rsp_type_code VARCHAR(20) NOT NULL,
    rsp_cntnt VARCHAR(4000) NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_survey_event_rsp PRIMARY KEY (rsp_id),
    CONSTRAINT uk_survey_event_rsp UNIQUE (post_id, user_id),
    CONSTRAINT ck_survey_event_rsp_type CHECK (rsp_type_code IN ('SURVEY','EVENT')),
    CONSTRAINT ck_survey_event_rsp_status CHECK (status_code IN ('DRAFT','SUBMITTED','CANCELED'))
);

CREATE TABLE tb_dev_doc_table (
    doc_id BIGINT NOT NULL,
    tbl_nm VARCHAR(64) NOT NULL,
    sort_ordr INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_dev_doc_table PRIMARY KEY (doc_id, tbl_nm)
);

-- ---------------------------------------------------------------------
-- 3. 외래키 (참조 테이블이 모두 만들어진 뒤 추가한다)
-- ---------------------------------------------------------------------
ALTER TABLE tb_dept ADD CONSTRAINT fk_tb_dept_parent FOREIGN KEY (parent_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user ADD CONSTRAINT fk_tb_user_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user ADD CONSTRAINT fk_tb_user_employee FOREIGN KEY (employee_id) REFERENCES tb_employee (employee_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_employee ADD CONSTRAINT fk_tb_employee_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_employee ADD CONSTRAINT fk_tb_employee_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_sys_config ADD CONSTRAINT fk_tb_sys_config_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_sec_policy ADD CONSTRAINT fk_tb_sec_policy_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_author_grp ADD CONSTRAINT fk_tb_author_grp_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_author ADD CONSTRAINT fk_tb_user_author_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_author ADD CONSTRAINT fk_tb_user_author_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_author ADD CONSTRAINT fk_tb_user_author_grp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_menu ADD CONSTRAINT fk_tb_menu_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_menu ADD CONSTRAINT fk_tb_menu_parent FOREIGN KEY (parent_menu_id) REFERENCES tb_menu (menu_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_prog ADD CONSTRAINT fk_tb_prog_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_prog_api_map ADD CONSTRAINT fk_prog_api_map_prog FOREIGN KEY (prog_id) REFERENCES tb_prog (prog_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_author_menu ADD CONSTRAINT fk_tb_author_menu_grp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_author_menu ADD CONSTRAINT fk_tb_author_menu_menu FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_author_prog ADD CONSTRAINT fk_tb_author_prog_grp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_author_prog ADD CONSTRAINT fk_tb_author_prog_prog FOREIGN KEY (prog_id) REFERENCES tb_prog (prog_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_menu_prog ADD CONSTRAINT fk_tb_menu_prog_menu FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_menu_prog ADD CONSTRAINT fk_tb_menu_prog_prog FOREIGN KEY (prog_id) REFERENCES tb_prog (prog_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_cmmn_code_grp ADD CONSTRAINT fk_tb_cmmn_code_grp_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_cmmn_code ADD CONSTRAINT fk_tb_cmmn_code_grp FOREIGN KEY (code_grp_id) REFERENCES tb_cmmn_code_grp (code_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_uom_position_standard ADD CONSTRAINT fk_tb_uom_position_standard_code FOREIGN KEY (cmmn_code_id) REFERENCES tb_cmmn_code (cmmn_code_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_uom_position_standard ADD CONSTRAINT fk_tb_uom_position_standard_parent FOREIGN KEY (parent_code_id) REFERENCES tb_cmmn_code (cmmn_code_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_uom_position_standard_sys ADD CONSTRAINT fk_tb_uom_position_standard_sys_code FOREIGN KEY (cmmn_code_id) REFERENCES tb_cmmn_code (cmmn_code_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_uom_position_standard_sys ADD CONSTRAINT fk_tb_uom_position_standard_sys_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_cmmn_msg ADD CONSTRAINT fk_tb_cmmn_msg_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_file_policy ADD CONSTRAINT fk_tb_file_policy_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_file_grp ADD CONSTRAINT fk_tb_file_grp_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_file ADD CONSTRAINT fk_tb_file_grp FOREIGN KEY (file_grp_id) REFERENCES tb_file_grp (file_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_ntcn_his ADD CONSTRAINT fk_tb_ntcn_his_tmpl FOREIGN KEY (ntcn_tmpl_id) REFERENCES tb_ntcn_tmpl (ntcn_tmpl_id) ON DELETE SET NULL ON UPDATE RESTRICT;
ALTER TABLE tb_ntcn_his ADD CONSTRAINT fk_tb_ntcn_his_receiver FOREIGN KEY (receiver_id) REFERENCES tb_user (user_id) ON DELETE SET NULL ON UPDATE RESTRICT;
ALTER TABLE tb_sys_log ADD CONSTRAINT fk_tb_sys_log_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE SET NULL ON UPDATE RESTRICT;
ALTER TABLE tb_sys_log ADD CONSTRAINT fk_tb_sys_log_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE SET NULL ON UPDATE RESTRICT;
ALTER TABLE tb_sys_log ADD CONSTRAINT fk_tb_sys_log_menu FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id) ON DELETE SET NULL ON UPDATE RESTRICT;
ALTER TABLE tb_sys_log ADD CONSTRAINT fk_tb_sys_log_parent FOREIGN KEY (parent_log_seq) REFERENCES tb_sys_log (log_seq) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_group ADD CONSTRAINT fk_tb_user_group_parent FOREIGN KEY (parent_group_id) REFERENCES tb_user_group (user_group_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_group_member ADD CONSTRAINT fk_tb_ugm_group FOREIGN KEY (user_group_id) REFERENCES tb_user_group (user_group_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_group_member ADD CONSTRAINT fk_tb_ugm_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_group_auth ADD CONSTRAINT fk_tb_uga_group FOREIGN KEY (user_group_id) REFERENCES tb_user_group (user_group_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_group_auth ADD CONSTRAINT fk_tb_uga_authgrp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_file_policy_ext ADD CONSTRAINT fk_tb_file_policy_ext_policy FOREIGN KEY (file_policy_id) REFERENCES tb_file_policy (file_policy_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_board ADD CONSTRAINT fk_tb_board_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_board_post ADD CONSTRAINT fk_tb_board_post_board FOREIGN KEY (board_id) REFERENCES tb_board (board_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_board_post ADD CONSTRAINT fk_tb_board_post_author FOREIGN KEY (author_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_board_comment ADD CONSTRAINT fk_tb_board_comment_post FOREIGN KEY (post_id) REFERENCES tb_board_post (post_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_board_comment ADD CONSTRAINT fk_tb_board_comment_author FOREIGN KEY (author_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_board_author ADD CONSTRAINT fk_tb_board_author_board FOREIGN KEY (board_id) REFERENCES tb_board (board_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_board_author ADD CONSTRAINT fk_tb_board_author_grp FOREIGN KEY (author_grp_id) REFERENCES tb_author_grp (author_grp_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_board ADD CONSTRAINT fk_tb_board_owner_dept FOREIGN KEY (owner_dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_personal_schedule ADD CONSTRAINT fk_personal_schedule_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_biz_calendar ADD CONSTRAINT fk_tb_biz_calendar_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_category ADD CONSTRAINT fk_tb_category_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_category ADD CONSTRAINT fk_tb_category_parent FOREIGN KEY (parent_category_id) REFERENCES tb_category (category_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_batch_job ADD CONSTRAINT fk_tb_batch_job_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_transfer ADD CONSTRAINT fk_tb_user_transfer_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_ops_check ADD CONSTRAINT fk_tb_ops_check_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_notice ADD CONSTRAINT fk_tb_notice_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_notice ADD CONSTRAINT fk_notice_post_dept FOREIGN KEY (post_dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_notice_target ADD CONSTRAINT fk_notice_target_notice FOREIGN KEY (notice_id) REFERENCES tb_notice (notice_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_notice_target ADD CONSTRAINT fk_notice_target_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_notice_read ADD CONSTRAINT fk_notice_read_notice FOREIGN KEY (notice_id) REFERENCES tb_notice (notice_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_notice_read ADD CONSTRAINT fk_notice_read_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_aprv_doc ADD CONSTRAINT fk_tb_aprv_doc_drafter FOREIGN KEY (drafter_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_aprv_line ADD CONSTRAINT fk_tb_aprv_line_doc FOREIGN KEY (aprv_doc_id) REFERENCES tb_aprv_doc (aprv_doc_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_aprv_line ADD CONSTRAINT fk_tb_aprv_line_user FOREIGN KEY (approver_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_user_leave ADD CONSTRAINT fk_tb_user_leave_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE ON UPDATE RESTRICT;
ALTER TABLE tb_doc_document ADD CONSTRAINT fk_doc_owner FOREIGN KEY (owner_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_doc_share ADD CONSTRAINT fk_doc_share_doc FOREIGN KEY (doc_id) REFERENCES tb_doc_document (doc_id) ON DELETE CASCADE;
ALTER TABLE tb_doc_share ADD CONSTRAINT fk_doc_share_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_attendance ADD CONSTRAINT fk_attendance_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_leave_balance ADD CONSTRAINT fk_leave_balance_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_leave_request ADD CONSTRAINT fk_leave_request_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_leave_request ADD CONSTRAINT fk_leave_request_aprv FOREIGN KEY (aprv_doc_id) REFERENCES tb_aprv_doc (aprv_doc_id) ON DELETE SET NULL ON UPDATE RESTRICT;
ALTER TABLE tb_std_term ADD CONSTRAINT fk_std_term_domain FOREIGN KEY (domain_id) REFERENCES tb_std_domain (domain_id);
ALTER TABLE tb_std_term_word ADD CONSTRAINT fk_std_term_word_term FOREIGN KEY (term_id) REFERENCES tb_std_term (term_id);
ALTER TABLE tb_std_term_word ADD CONSTRAINT fk_std_term_word_word FOREIGN KEY (word_id) REFERENCES tb_std_word (word_id);
ALTER TABLE tb_std_request ADD CONSTRAINT fk_std_request_user FOREIGN KEY (requester_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_std_request ADD CONSTRAINT fk_std_request_assignee FOREIGN KEY (assignee_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_dev_task ADD CONSTRAINT fk_dev_task_user FOREIGN KEY (assignee_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_user_concurrent_post ADD CONSTRAINT fk_conc_post_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_user_concurrent_post ADD CONSTRAINT fk_conc_post_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id);
ALTER TABLE tb_dept_manager ADD CONSTRAINT fk_dept_manager_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id);
ALTER TABLE tb_dept_manager ADD CONSTRAINT fk_dept_manager_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_batch_run ADD CONSTRAINT fk_batch_run_job FOREIGN KEY (job_id) REFERENCES tb_batch_job (job_id);
ALTER TABLE tb_svc_request ADD CONSTRAINT fk_svc_request_user FOREIGN KEY (requester_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_user_favorite ADD CONSTRAINT fk_user_favorite_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE;
ALTER TABLE tb_user_favorite ADD CONSTRAINT fk_user_favorite_menu FOREIGN KEY (menu_id) REFERENCES tb_menu (menu_id) ON DELETE CASCADE;
ALTER TABLE tb_user_ntcn_setting ADD CONSTRAINT fk_user_ntcn_setting_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE;
ALTER TABLE tb_inquiry ADD CONSTRAINT fk_tb_inquiry_requester FOREIGN KEY (requester_id) REFERENCES tb_user (user_id) ON DELETE RESTRICT ON UPDATE RESTRICT;
ALTER TABLE tb_if_run ADD CONSTRAINT fk_if_run_system FOREIGN KEY (system_code) REFERENCES tb_if_system (system_code);
ALTER TABLE tb_if_record ADD CONSTRAINT fk_if_record_run FOREIGN KEY (run_id) REFERENCES tb_if_run (run_id);
ALTER TABLE tb_if_command ADD CONSTRAINT fk_if_command_request FOREIGN KEY (request_id) REFERENCES tb_if_request (request_id);
ALTER TABLE tb_if_command ADD CONSTRAINT fk_if_command_system FOREIGN KEY (system_code) REFERENCES tb_if_system (system_code);
ALTER TABLE tb_if_command ADD CONSTRAINT fk_if_command_record FOREIGN KEY (record_id) REFERENCES tb_if_record (record_id);
ALTER TABLE tb_meet_rsv ADD CONSTRAINT fk_meet_rsv_room FOREIGN KEY (room_id) REFERENCES tb_meet_room (room_id);
ALTER TABLE tb_meet_rsv ADD CONSTRAINT fk_meet_rsv_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_meet_rsv ADD CONSTRAINT fk_meet_rsv_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id) ON DELETE SET NULL ON UPDATE RESTRICT;
ALTER TABLE tb_survey_event_rsp ADD CONSTRAINT fk_survey_event_rsp_post FOREIGN KEY (post_id) REFERENCES tb_board_post (post_id);
ALTER TABLE tb_survey_event_rsp ADD CONSTRAINT fk_survey_event_rsp_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_dev_doc_table ADD CONSTRAINT fk_dev_doc_table_doc FOREIGN KEY (doc_id) REFERENCES tb_dev_doc (doc_id) ON DELETE CASCADE;

-- ---------------------------------------------------------------------
-- 4. 인덱스
-- ---------------------------------------------------------------------
CREATE INDEX ix_tb_dept_parent_sort ON tb_dept (parent_id, sort_ordr);
CREATE INDEX ix_tb_user_dept_status ON tb_user (dept_id, status_code, use_yn);
CREATE INDEX ix_tb_user_email ON tb_user (email);
CREATE INDEX ix_tb_employee_dept_status ON tb_employee (sys_id, dept_id, status_code, use_yn);
CREATE INDEX ix_tb_sys_config_sys_use ON tb_sys_config (sys_id, use_yn);
CREATE INDEX ix_tb_author_grp_sys_use ON tb_author_grp (sys_id, use_yn);
CREATE INDEX ix_tb_user_author_user_sys ON tb_user_author (user_id, sys_id);
CREATE INDEX ix_tb_user_author_valid_to ON tb_user_author (valid_to, user_id);
CREATE INDEX ix_tb_menu_parent_sort ON tb_menu (sys_id, parent_menu_id, sort_ordr);
CREATE INDEX ix_tb_prog_sys_use ON tb_prog (sys_id, use_yn);
CREATE INDEX ix_prog_api_map_prog ON tb_prog_api_map (prog_id, sort_no);
CREATE INDEX ix_tb_author_menu_menu ON tb_author_menu (menu_id);
CREATE INDEX ix_tb_author_prog_prog ON tb_author_prog (prog_id);
CREATE INDEX ix_tb_menu_prog_prog ON tb_menu_prog (prog_id);
CREATE INDEX ix_tb_cmmn_code_grp_use ON tb_cmmn_code_grp (sys_id, use_yn);
CREATE INDEX ix_tb_cmmn_code_sort ON tb_cmmn_code (code_grp_id, use_yn, sort_ordr);
CREATE INDEX ix_tb_uom_position_standard_parent ON tb_uom_position_standard (parent_code_id);
CREATE INDEX ix_tb_uom_position_standard_period ON tb_uom_position_standard (apply_status_code, valid_from, valid_to);
CREATE INDEX ix_tb_uom_position_standard_his_code ON tb_uom_position_standard_his (cmmn_code_id, changed_at);
CREATE INDEX ix_tb_cmmn_msg_lookup ON tb_cmmn_msg (msg_code, lang_code, use_yn);
CREATE INDEX ix_tb_file_grp_ref ON tb_file_grp (ref_type, ref_id);
CREATE INDEX ix_tb_file_grp_order ON tb_file (file_grp_id, del_yn, file_sort_ordr);
CREATE INDEX ix_tb_ntcn_his_receiver_date ON tb_ntcn_his (receiver_id, created_at);
CREATE INDEX ix_tb_ntcn_his_status_date ON tb_ntcn_his (send_status_code, created_at);
CREATE INDEX ix_ntcn_his_inbox ON tb_ntcn_his (receiver_id, read_at, created_at);
CREATE INDEX ix_tb_sys_log_cat_date ON tb_sys_log (log_cat_cd, created_at);
CREATE INDEX ix_tb_sys_log_status ON tb_sys_log (process_status_code, created_at);
CREATE INDEX ix_tb_sys_log_trace ON tb_sys_log (trace_id);
CREATE INDEX ix_tb_sys_log_user_date ON tb_sys_log (user_id, created_at);
CREATE INDEX ix_tb_sys_log_login_date ON tb_sys_log (login_id, created_at);
CREATE INDEX ix_tb_sys_log_target_date ON tb_sys_log (target_type, target_id, created_at);
CREATE INDEX ix_tb_user_author_his_user ON tb_user_author_his (user_id, created_at);
CREATE INDEX ix_tb_ugm_group ON tb_user_group_member (user_group_id, valid_to);
CREATE INDEX ix_tb_ugm_user ON tb_user_group_member (user_id);
CREATE INDEX ix_tb_ugm_period ON tb_user_group_member (user_group_id, user_id, valid_from, valid_to);
CREATE INDEX ix_tb_uga_group ON tb_user_group_auth (user_group_id, valid_to);
CREATE INDEX ix_tb_board_post_board ON tb_board_post (board_id, post_status_code, created_at);
CREATE INDEX ix_tb_board_comment_post ON tb_board_comment (post_id, comment_id);
CREATE INDEX ix_personal_schedule_user_date ON tb_personal_schedule (user_id, schedule_date);
CREATE INDEX ix_tb_biz_calendar_period ON tb_biz_calendar (sys_id, cal_type_code, start_date);
CREATE INDEX ix_tb_user_transfer_user ON tb_user_transfer (user_id, effective_date);
CREATE INDEX ix_tb_user_transfer_status ON tb_user_transfer (transfer_status_code, effective_date);
CREATE INDEX ix_tb_master_change_target ON tb_master_change_his (target_code, ref_id, created_at);
CREATE INDEX ix_tb_master_change_his_target ON tb_master_change_his (target_code, created_at);
CREATE INDEX ix_tb_notice_list ON tb_notice (sys_id, notice_status_code, pin_yn, created_at);
CREATE INDEX ix_notice_scope ON tb_notice (scope_code, target_dept_id, post_start_date, post_end_date);
CREATE INDEX ix_tb_aprv_doc_drafter ON tb_aprv_doc (drafter_id, status_code, created_at);
CREATE INDEX ix_tb_aprv_doc_resource ON tb_aprv_doc (resource_type, resource_id);
CREATE INDEX ix_tb_aprv_line_waiting ON tb_aprv_line (approver_id, decision_code, aprv_doc_id, step_no);
CREATE INDEX ix_tb_user_leave_user ON tb_user_leave (user_id, start_date);
CREATE INDEX ix_tb_user_leave_status ON tb_user_leave (status_code, created_at);
CREATE INDEX ix_doc_document_dept ON tb_doc_document (dept_id, scope_code, use_yn);
CREATE INDEX ix_doc_share_user ON tb_doc_share (user_id, expires_on);
CREATE INDEX ix_leave_request_user ON tb_leave_request (user_id, start_date);
CREATE INDEX ix_leave_request_status ON tb_leave_request (status_code, created_at);
CREATE INDEX ix_std_request_requester ON tb_std_request (requester_id, status_code);
CREATE INDEX ix_std_request_status ON tb_std_request (status_code, created_at);
CREATE INDEX ix_std_request_assignee ON tb_std_request (assignee_id, status_code);
CREATE INDEX ix_dev_task_assignee ON tb_dev_task (assignee_id, status_code, due_date);
CREATE INDEX ix_dev_milestone_date ON tb_dev_milestone (ms_date);
CREATE INDEX ix_dev_build_project ON tb_dev_build (project_name, build_id);
CREATE INDEX ix_conc_post_user ON tb_user_concurrent_post (user_id, use_yn);
CREATE INDEX ix_conc_post_dept ON tb_user_concurrent_post (dept_id, use_yn);
CREATE INDEX ix_dept_manager_dept ON tb_dept_manager (dept_id, use_yn);
CREATE INDEX ix_dept_manager_user ON tb_dept_manager (user_id, use_yn);
CREATE INDEX ix_faq_category ON tb_faq (category_code, use_yn, sort_ordr);
CREATE INDEX ix_banner_period ON tb_banner (use_yn, start_date, end_date);
CREATE INDEX ix_batch_run_job ON tb_batch_run (job_id, started_at);
CREATE INDEX ix_batch_run_status ON tb_batch_run (status_code, started_at);
CREATE INDEX ix_svc_request_requester ON tb_svc_request (requester_id, status_code, created_at);
CREATE INDEX ix_svc_request_status ON tb_svc_request (status_code, created_at);
CREATE INDEX ix_tb_inquiry_requester ON tb_inquiry (requester_id, created_at, inquiry_id);
CREATE INDEX ix_tb_inquiry_status ON tb_inquiry (requester_id, status_code, created_at, inquiry_id);
CREATE INDEX ix_tb_auth_request_status ON tb_auth_request (status_code, created_at, auth_request_id);
CREATE INDEX ix_tb_auth_request_email ON tb_auth_request (email, created_at);
CREATE INDEX ix_if_run_date ON tb_if_run (created_at, system_code, status_code);
CREATE INDEX ix_if_command_pending ON tb_if_command (system_code, status_code, created_at);

-- ---------------------------------------------------------------------
-- 5. 테이블·컬럼 설명 (H2 COMMENT ON, IDE Database 도구에서 확인)
-- ---------------------------------------------------------------------
COMMENT ON TABLE tb_sys IS '시스템 정보';
COMMENT ON COLUMN tb_sys.sys_id IS '관리 대상 업무 시스템 고유 식별자(PK)';
COMMENT ON COLUMN tb_sys.sys_code IS '업무 시스템 코드(중복 불가)';
COMMENT ON COLUMN tb_sys.sys_nm IS '관리 대상 업무 시스템명';
COMMENT ON COLUMN tb_sys.sys_desc IS '시스템의 목적 및 주요 기능 설명';
COMMENT ON COLUMN tb_sys.domain_url IS '업무 시스템의 대표 접속 URL';
COMMENT ON COLUMN tb_sys.use_yn IS '시스템 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_sys.created_at IS '시스템 정보 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_sys.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_sys.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_sys.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON TABLE tb_dept IS '조직·부서 정보';
COMMENT ON COLUMN tb_dept.dept_id IS '조직·부서 고유 식별자(PK)';
COMMENT ON COLUMN tb_dept.parent_id IS '상위 부서 식별자(tb_dept.dept_id 참조, 최상위 부서는 NULL)';
COMMENT ON COLUMN tb_dept.dept_code IS '부서 업무 코드(D + 숫자 9자리, 중복 불가)';
COMMENT ON COLUMN tb_dept.dept_nm IS '조직도 및 화면에 표시하는 부서명';
COMMENT ON COLUMN tb_dept.dept_nm_en IS 'Department English name';
COMMENT ON COLUMN tb_dept.dept_type_code IS 'HQ/DIVISION/TEAM/PART/TF';
COMMENT ON COLUMN tb_dept.source_code IS 'HR or LOCAL; server integration only';
COMMENT ON COLUMN tb_dept.portal_visible_yn IS 'Portal directory visibility';
COMMENT ON COLUMN tb_dept.approval_auto_yn IS 'Default department head approval mapping';
COMMENT ON COLUMN tb_dept.valid_from IS 'Validity start';
COMMENT ON COLUMN tb_dept.valid_to IS 'Validity end';
COMMENT ON COLUMN tb_dept.dept_desc IS '부서의 역할 및 담당 업무 설명';
COMMENT ON COLUMN tb_dept.dept_path IS '최상위 부서부터 현재 부서까지의 계층 경로';
COMMENT ON COLUMN tb_dept.dept_level IS '조직 계층 깊이(최상위 부서는 1)';
COMMENT ON COLUMN tb_dept.sort_ordr IS '동일 상위 부서 내 표시 순서(오름차순)';
COMMENT ON COLUMN tb_dept.use_yn IS '부서 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_dept.created_at IS '부서 정보 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_dept.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_dept.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_dept.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON TABLE tb_user IS '사용자 정보';
COMMENT ON COLUMN tb_user.user_id IS '사용자 고유 식별자(PK, 로그인 ID와 구분)';
COMMENT ON COLUMN tb_user.external_no IS 'External account management number';
COMMENT ON COLUMN tb_user.user_nm_en IS 'English name for non-staff accounts';
COMMENT ON COLUMN tb_user.extension_tel IS 'Extension telephone';
COMMENT ON COLUMN tb_user.admin_memo IS 'Administrator memo; never diagnostic logged';
COMMENT ON COLUMN tb_user.valid_from IS 'Account validity start';
COMMENT ON COLUMN tb_user.valid_to IS 'Account validity end; finite for new external users';
COMMENT ON COLUMN tb_user.auth_version IS 'Session revocation epoch';
COMMENT ON COLUMN tb_user.login_id IS '로그인에 사용하는 계정 ID(중복 불가)';
COMMENT ON COLUMN tb_user.employee_id IS '연결된 직원 식별자(tb_employee.employee_id 참조, 직원이 아닌 외주·계약 사용자는 NULL)';
COMMENT ON COLUMN tb_user.user_nm IS '사용자 성명(직원 아닌 사용자만 입력, 직원 연결 시 NULL이며 tb_employee.employee_nm 을 쓴다)';
COMMENT ON COLUMN tb_user.password_hash IS '단방향 비밀번호 해시값(SSO 계정은 NULL 허용)';
COMMENT ON COLUMN tb_user.auth_type_code IS '인증 유형 코드(LOCAL, SSO 등)';
COMMENT ON COLUMN tb_user.dept_id IS '사용자의 현재 소속 부서 식별자(tb_dept.dept_id 참조)';
COMMENT ON COLUMN tb_user.position_code IS '사용자 직급 코드(직급 공통코드 기준)';
COMMENT ON COLUMN tb_user.duty_code IS '사용자 직책 코드(직책 공통코드 기준)';
COMMENT ON COLUMN tb_user.email IS '사용자 이메일 주소';
COMMENT ON COLUMN tb_user.mobile_no IS '사용자 휴대전화번호';
COMMENT ON COLUMN tb_user.status_code IS '계정 상태 코드(ACTIVE, LOCKED, DORMANT 등)';
COMMENT ON COLUMN tb_user.password_err_cnt IS '비밀번호 검증 실패 누적 횟수';
COMMENT ON COLUMN tb_user.lock_yn IS '계정 잠금 여부(Y: 잠금, N: 잠금 해제)';
COMMENT ON COLUMN tb_user.locked_at IS '계정 잠금 일시(밀리초)';
COMMENT ON COLUMN tb_user.last_login_at IS '최종 로그인 성공 일시(밀리초)';
COMMENT ON COLUMN tb_user.use_yn IS '사용자 계정 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_user.created_at IS '사용자 정보 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_user.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_user.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_user.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_user.password_hist_json IS '최근 비밀번호 해시 이력 JSON(재사용 금지 검증용, 평문 저장 금지)';
COMMENT ON COLUMN tb_user.password_chg_at IS '비밀번호 최종 변경 일시';
COMMENT ON COLUMN tb_user.work_desc IS '담당 업무 설명(임직원 찾기 검색 대상)';
COMMENT ON COLUMN tb_user.photo_file_id IS '프로필 사진 파일 ID(tb_file)';
COMMENT ON COLUMN tb_user.pref_json IS '개인 설정 JSON(즐겨찾기 순서·대결 설정 등)';
COMMENT ON TABLE tb_employee IS 'WCPS 사원 인사정보';
COMMENT ON COLUMN tb_employee.employee_id IS '사원 고유 식별자(PK)';
COMMENT ON COLUMN tb_employee.sys_id IS '사원이 소속된 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_employee.employee_no IS '시스템 내 중복 불가 사번';
COMMENT ON COLUMN tb_employee.employee_card_no IS '인사카드번호(목록 응답에서는 제외)';
COMMENT ON COLUMN tb_employee.employee_nm IS '사원 성명';
COMMENT ON COLUMN tb_employee.dept_id IS '현재 소속 부서 식별자(tb_dept.dept_id 참조)';
COMMENT ON COLUMN tb_employee.position_code IS '직급 또는 직군';
COMMENT ON COLUMN tb_employee.duty_code IS '직책 또는 직무';
COMMENT ON COLUMN tb_employee.status_code IS '재직 상태(ACTIVE, ON_LEAVE, RETIRED)';
COMMENT ON COLUMN tb_employee.email IS '업무 이메일 주소';
COMMENT ON COLUMN tb_employee.mobile_no IS '사원 연락처';
COMMENT ON COLUMN tb_employee.extension_no IS '업무 내선번호';
COMMENT ON COLUMN tb_employee.use_yn IS '사용 여부(Y: 사용, N: 삭제 처리)';
COMMENT ON COLUMN tb_employee.created_at IS '사원 정보 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_employee.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_employee.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_employee.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON TABLE tb_sys_config IS '시스템 운영 설정';
COMMENT ON COLUMN tb_sys_config.config_id IS '시스템 설정 고유 식별자(PK)';
COMMENT ON COLUMN tb_sys_config.sys_id IS '설정을 적용할 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_sys_config.config_key IS '시스템 내 설정 항목을 식별하는 키(시스템별 중복 불가)';
COMMENT ON COLUMN tb_sys_config.config_val IS '설정 키에 대응하는 값';
COMMENT ON COLUMN tb_sys_config.value_type_code IS '설정 값 자료형 코드(STRING, NUMBER, BOOLEAN, JSON)';
COMMENT ON COLUMN tb_sys_config.secret_yn IS '민감정보 마스킹 여부(Y: 마스킹, N: 일반)';
COMMENT ON COLUMN tb_sys_config.config_desc IS '설정 목적, 허용값 및 적용 조건 설명';
COMMENT ON COLUMN tb_sys_config.use_yn IS '설정 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_sys_config.created_at IS '설정 정보 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_sys_config.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_sys_config.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_sys_config.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_sys_config.conf_cat_code IS '설정 분류(SEC 보안, CAL 캘린더, ETC 기타 등)';
COMMENT ON TABLE tb_sec_policy IS '로그인 및 보안 정책';
COMMENT ON COLUMN tb_sec_policy.policy_id IS '로그인·보안 정책 고유 식별자(PK)';
COMMENT ON COLUMN tb_sec_policy.sys_id IS '보안 정책 적용 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_sec_policy.password_change_cycle IS '비밀번호 변경 주기(단위: 일)';
COMMENT ON COLUMN tb_sec_policy.max_err_cnt IS '계정 잠금 판단 비밀번호 검증 실패 허용 횟수';
COMMENT ON COLUMN tb_sec_policy.session_timeout_min IS '사용자 세션의 유휴 만료 시간(단위: 분)';
COMMENT ON COLUMN tb_sec_policy.password_min_length IS '비밀번호 최소 길이(8자 이상)';
COMMENT ON COLUMN tb_sec_policy.password_complexity_code IS '비밀번호 복잡도 정책 코드(BASIC, MIXED, STRICT)';
COMMENT ON COLUMN tb_sec_policy.use_yn IS '보안 정책 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_sec_policy.created_at IS '보안 정책 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_sec_policy.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_sec_policy.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_sec_policy.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_sec_policy.password_history_cnt IS '비밀번호 재사용 금지 횟수(최근 N회)';
COMMENT ON COLUMN tb_sec_policy.password_rule_json IS '비밀번호 규칙 JSON(영문·숫자·특수문자 필수 여부)';
COMMENT ON TABLE tb_author_grp IS '권한그룹 정보';
COMMENT ON COLUMN tb_author_grp.author_grp_id IS '권한그룹 고유 식별자(PK)';
COMMENT ON COLUMN tb_author_grp.sys_id IS '권한그룹 소속 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_author_grp.author_grp_code IS '권한그룹 업무 코드(시스템 내 중복 불가)';
COMMENT ON COLUMN tb_author_grp.author_grp_nm IS '권한그룹명';
COMMENT ON COLUMN tb_author_grp.author_desc IS '권한그룹의 목적, 부여 대상 및 운영 기준 설명';
COMMENT ON COLUMN tb_author_grp.data_scope_code IS '데이터 접근범위 코드(ALL: 전체, DEPT: 소속 부서, SELF: 본인)';
COMMENT ON COLUMN tb_author_grp.role_type_code IS '역할 구분(SYS: 시스템관리자, BIZ: 업무·직책)';
COMMENT ON COLUMN tb_author_grp.prio_ord IS '권한 우선순위(숫자가 낮을수록 우선 적용)';
COMMENT ON COLUMN tb_author_grp.act_read_yn IS '기본 조회(Read) 권한';
COMMENT ON COLUMN tb_author_grp.act_create_yn IS '기본 등록(Create) 권한';
COMMENT ON COLUMN tb_author_grp.act_update_yn IS '기본 수정(Update) 권한';
COMMENT ON COLUMN tb_author_grp.act_delete_yn IS '기본 삭제(Delete) 권한';
COMMENT ON COLUMN tb_author_grp.act_appr_yn IS '결재·검토 승인/반려 권한';
COMMENT ON COLUMN tb_author_grp.act_excel_yn IS '목록 엑셀 다운로드 권한';
COMMENT ON COLUMN tb_author_grp.act_unmask_yn IS '개인정보 마스킹 해제 권한(사유 입력 필수)';
COMMENT ON COLUMN tb_author_grp.sys_dflt_yn IS '시스템 기본 역할 여부(Y 면 삭제·중지 차단)';
COMMENT ON COLUMN tb_author_grp.use_yn IS '권한그룹 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_author_grp.created_at IS '권한그룹 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_author_grp.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_author_grp.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_author_grp.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON TABLE tb_user_author IS '사용자별 권한 매핑';
COMMENT ON COLUMN tb_user_author.user_author_id IS '사용자·권한그룹 매핑 고유 식별자(PK)';
COMMENT ON COLUMN tb_user_author.user_id IS '권한그룹을 부여받은 사용자 식별자(tb_user.user_id 참조)';
COMMENT ON COLUMN tb_user_author.sys_id IS '권한 적용 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_user_author.author_grp_id IS '사용자에게 부여한 권한그룹 식별자(tb_author_grp.author_grp_id 참조)';
COMMENT ON COLUMN tb_user_author.valid_from IS '권한 유효 시작일(NULL이면 즉시 적용)';
COMMENT ON COLUMN tb_user_author.valid_to IS '권한 유효 종료일(NULL이면 무기한)';
COMMENT ON COLUMN tb_user_author.created_at IS '사용자·권한그룹 매핑 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_user_author.created_by IS '권한그룹 최초 부여자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_user_author.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_user_author.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_user_author.grant_reason IS '부여 사유(개인 예외 권한)';
COMMENT ON COLUMN tb_user_author.data_scope_code IS '열람범위 재지정(ALL/DIV/DEPT/SELF, NULL 이면 권한그룹 기본값)';
COMMENT ON COLUMN tb_user_author.expire_logged_yn IS '만료 감사 기록 여부(만료 배치 멱등용)';
COMMENT ON TABLE tb_menu IS '메뉴 정보';
COMMENT ON COLUMN tb_menu.menu_id IS '메뉴 고유 식별자(PK)';
COMMENT ON COLUMN tb_menu.sys_id IS '메뉴가 속한 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_menu.parent_menu_id IS '상위 메뉴 식별자(tb_menu.menu_id 참조, 최상위 메뉴는 NULL)';
COMMENT ON COLUMN tb_menu.menu_code IS '메뉴 업무 코드(시스템별 중복 불가)';
COMMENT ON COLUMN tb_menu.menu_nm IS '화면에 표시하는 메뉴명';
COMMENT ON COLUMN tb_menu.menu_type_code IS '메뉴 유형 코드(group: 분류폴더, main: 기본화면, popup: 팝업·숨김화면, link: 외부링크)';
COMMENT ON COLUMN tb_menu.menu_url IS '메뉴 선택 시 이동할 화면 URL(분류 메뉴는 NULL 허용)';
COMMENT ON COLUMN tb_menu.icon_code IS '메뉴 아이콘 코드(화면 아이콘 식별값, 영소문자·숫자·하이픈)';
COMMENT ON COLUMN tb_menu.sort_ordr IS '동일 상위 메뉴 내 표시 순서(오름차순)';
COMMENT ON COLUMN tb_menu.display_yn IS '메뉴 표시 여부(Y: 표시, N: 숨김)';
COMMENT ON COLUMN tb_menu.use_yn IS '메뉴 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_menu.created_at IS '메뉴 정보 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_menu.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_menu.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_menu.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_menu.menu_desc IS '메뉴 설명';
COMMENT ON COLUMN tb_menu.sys_menu_yn IS '시스템 메뉴 잠금 여부(Y/N, Y 이면 삭제·미사용·이동 금지)';
COMMENT ON COLUMN tb_menu.version IS '낙관적 잠금 버전(메뉴 관리 신규 API 전용)';
COMMENT ON COLUMN tb_menu.portal_type_code IS '포털 구분(ADMIN 관리자, USER 일반, DEV 개발자)';
COMMENT ON COLUMN tb_menu.supp_read_yn IS '화면 지원 버튼: 조회';
COMMENT ON COLUMN tb_menu.supp_create_yn IS '화면 지원 버튼: 등록';
COMMENT ON COLUMN tb_menu.supp_update_yn IS '화면 지원 버튼: 수정';
COMMENT ON COLUMN tb_menu.supp_delete_yn IS '화면 지원 버튼: 삭제';
COMMENT ON COLUMN tb_menu.supp_excel_yn IS '화면 지원 버튼: 엑셀';
COMMENT ON TABLE tb_prog IS '프로그램 및 API 관리';
COMMENT ON COLUMN tb_prog.prog_id IS '프로그램·API 고유 식별자(PK)';
COMMENT ON COLUMN tb_prog.sys_id IS '시스템 고유 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_prog.prog_code IS '프로그램·API 업무 코드(시스템 내 중복 불가)';
COMMENT ON COLUMN tb_prog.prog_nm IS '프로그램·API의 기능을 나타내는 명칭';
COMMENT ON COLUMN tb_prog.prog_url IS '프로그램·API 요청 경로';
COMMENT ON COLUMN tb_prog.http_method IS 'API 요청 HTTP 메서드(GET, POST, PUT, PATCH, DELETE 등)';
COMMENT ON COLUMN tb_prog.use_yn IS '프로그램·API 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_prog.prog_type_cd IS '프로그램 유형(SCR 화면/API/BAT 배치)';
COMMENT ON COLUMN tb_prog.biz_cd IS '업무 구분 코드(FIN/SALE/PUR/LOGI/CS/HR/SYS)';
COMMENT ON COLUMN tb_prog.prog_desc IS '프로그램 설명';
COMMENT ON COLUMN tb_prog.btn_codes IS '화면 지원 버튼 코드(쉼표 구분: READ,CREATE,UPDATE,DELETE,EXCEL)';
COMMENT ON COLUMN tb_prog.batch_job_id IS '배치 Job/Bean ID(BAT 전용)';
COMMENT ON COLUMN tb_prog.batch_cron IS '배치 실행 주기 Cron(BAT 전용)';
COMMENT ON COLUMN tb_prog.batch_desc IS '배치 실행 설명(BAT 전용)';
COMMENT ON COLUMN tb_prog.manual_run_yn IS '배치 수동 즉시실행 허용 여부(Y/N)';
COMMENT ON COLUMN tb_prog.created_at IS '프로그램·API 정보 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_prog.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_prog.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_prog.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON TABLE tb_prog_api_map IS '화면 프로그램의 백엔드 API 보안 매핑';
COMMENT ON COLUMN tb_prog_api_map.map_id IS '화면·API 보안 매핑 ID(PK)';
COMMENT ON COLUMN tb_prog_api_map.prog_id IS '화면 프로그램 ID(tb_prog)';
COMMENT ON COLUMN tb_prog_api_map.http_method IS 'HTTP 메서드(GET/POST/PUT/PATCH/DELETE)';
COMMENT ON COLUMN tb_prog_api_map.api_path IS '백엔드 REST API 경로(Ant Pattern)';
COMMENT ON COLUMN tb_prog_api_map.action_cd IS '요구 행위 권한(READ/CREATE/UPDATE/DELETE/EXCEL)';
COMMENT ON COLUMN tb_prog_api_map.audit_yn IS '감사로그 기록 여부(Y/N)';
COMMENT ON COLUMN tb_prog_api_map.sort_no IS '표시 순서';
COMMENT ON COLUMN tb_prog_api_map.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_prog_api_map.created_by IS '최초 생성자 ID';
COMMENT ON TABLE tb_author_menu IS '권한그룹별 메뉴 접근 권한';
COMMENT ON COLUMN tb_author_menu.author_menu_id IS '권한그룹·메뉴 접근권한 고유 식별자(PK)';
COMMENT ON COLUMN tb_author_menu.author_grp_id IS '접근권한을 부여할 권한그룹 식별자(tb_author_grp.author_grp_id 참조)';
COMMENT ON COLUMN tb_author_menu.menu_id IS '접근권한 적용 메뉴 식별자(tb_menu.menu_id 참조)';
COMMENT ON COLUMN tb_author_menu.inquire_yn IS '메뉴 조회 권한 여부(Y: 허용, N: 불허)';
COMMENT ON COLUMN tb_author_menu.create_yn IS '메뉴 등록 권한 여부(Y: 허용, N: 불허)';
COMMENT ON COLUMN tb_author_menu.update_yn IS '메뉴 수정 권한 여부(Y: 허용, N: 불허)';
COMMENT ON COLUMN tb_author_menu.delete_yn IS '메뉴 삭제 권한 여부(Y: 허용, N: 불허)';
COMMENT ON COLUMN tb_author_menu.export_yn IS '메뉴 엑셀/파일 다운로드 권한 여부(Y: 허용, N: 불허)';
COMMENT ON COLUMN tb_author_menu.created_at IS '권한그룹·메뉴 접근권한 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_author_menu.created_by IS '접근권한 최초 설정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_author_menu.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_author_menu.updated_by IS '접근권한 최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON TABLE tb_author_prog IS '권한그룹별 API 접근 권한';
COMMENT ON COLUMN tb_author_prog.author_prog_id IS '권한그룹·API 매핑 고유 식별자(PK)';
COMMENT ON COLUMN tb_author_prog.author_grp_id IS '권한그룹 고유 식별자(tb_author_grp.author_grp_id 참조)';
COMMENT ON COLUMN tb_author_prog.prog_id IS '프로그램·API 고유 식별자(tb_prog.prog_id 참조)';
COMMENT ON COLUMN tb_author_prog.access_yn IS 'API 접근 허용 여부(Y: 허용, N: 불허)';
COMMENT ON COLUMN tb_author_prog.created_at IS '최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_author_prog.created_by IS '최초 생성자 식별값';
COMMENT ON COLUMN tb_author_prog.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_author_prog.updated_by IS '최종 수정자 식별값';
COMMENT ON TABLE tb_menu_prog IS '메뉴별 호출 API 연결 정보';
COMMENT ON COLUMN tb_menu_prog.menu_prog_id IS '메뉴·API 매핑 고유 식별자(PK)';
COMMENT ON COLUMN tb_menu_prog.menu_id IS '메뉴 고유 식별자(tb_menu.menu_id 참조)';
COMMENT ON COLUMN tb_menu_prog.prog_id IS '프로그램·API 고유 식별자(tb_prog.prog_id 참조)';
COMMENT ON COLUMN tb_menu_prog.created_at IS '최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_menu_prog.created_by IS '최초 생성자 식별값';
COMMENT ON TABLE tb_cmmn_code_grp IS '공통코드 그룹';
COMMENT ON COLUMN tb_cmmn_code_grp.code_grp_id IS '공통코드 그룹 고유 식별자(PK)';
COMMENT ON COLUMN tb_cmmn_code_grp.sys_id IS '소속 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_cmmn_code_grp.code_grp_code IS '공통코드 그룹 업무 코드(시스템 내 중복 불가)';
COMMENT ON COLUMN tb_cmmn_code_grp.code_grp_nm IS '공통코드 그룹명';
COMMENT ON COLUMN tb_cmmn_code_grp.code_grp_desc IS '코드그룹의 목적 및 상세코드 운영 기준 설명';
COMMENT ON COLUMN tb_cmmn_code_grp.use_yn IS '코드그룹 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_cmmn_code_grp.attr_1_nm IS '확장속성 1 용도(상세코드 attr_1 의 의미)';
COMMENT ON COLUMN tb_cmmn_code_grp.attr_2_nm IS '확장속성 2 용도';
COMMENT ON COLUMN tb_cmmn_code_grp.attr_3_nm IS '확장속성 3 용도';
COMMENT ON COLUMN tb_cmmn_code_grp.attr_4_nm IS '확장속성 4 용도';
COMMENT ON COLUMN tb_cmmn_code_grp.attr_5_nm IS '확장속성 5 용도';
COMMENT ON COLUMN tb_cmmn_code_grp.created_at IS '코드그룹 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_cmmn_code_grp.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_cmmn_code_grp.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_cmmn_code_grp.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_cmmn_code_grp.sys_type_code IS '시스템 구분(공통코드가 속한 업무 영역)';
COMMENT ON TABLE tb_cmmn_code IS '공통코드 상세';
COMMENT ON COLUMN tb_cmmn_code.cmmn_code_id IS '공통코드 상세 고유 식별자(PK)';
COMMENT ON COLUMN tb_cmmn_code.code_grp_id IS '소속 코드그룹 식별자(tb_cmmn_code_grp.code_grp_id 참조)';
COMMENT ON COLUMN tb_cmmn_code.code_val IS '업무 데이터에 저장하는 상세코드 값(코드그룹 내 중복 불가)';
COMMENT ON COLUMN tb_cmmn_code.code_nm IS '상세코드 값에 대응하는 화면 표시 명칭';
COMMENT ON COLUMN tb_cmmn_code.sort_ordr IS '동일 코드그룹 내 표시 순서(오름차순)';
COMMENT ON COLUMN tb_cmmn_code.use_yn IS '상세코드 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_cmmn_code.attr_1 IS '확장속성 1 값';
COMMENT ON COLUMN tb_cmmn_code.attr_2 IS '확장속성 2 값';
COMMENT ON COLUMN tb_cmmn_code.attr_3 IS '확장속성 3 값';
COMMENT ON COLUMN tb_cmmn_code.attr_4 IS '확장속성 4 값';
COMMENT ON COLUMN tb_cmmn_code.attr_5 IS '확장속성 5 값';
COMMENT ON COLUMN tb_cmmn_code.created_at IS '상세코드 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_cmmn_code.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_cmmn_code.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_cmmn_code.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_cmmn_code.valid_from IS '유효 시작일';
COMMENT ON COLUMN tb_cmmn_code.valid_to IS '유효 종료일';
COMMENT ON TABLE tb_uom_position_standard IS '직급·직책·직무·직군 기준 부가정보';
COMMENT ON COLUMN tb_uom_position_standard.cmmn_code_id IS '공통코드 상세 ID(PK/FK)';
COMMENT ON COLUMN tb_uom_position_standard.code_eng_nm IS '영문명';
COMMENT ON COLUMN tb_uom_position_standard.parent_code_id IS '상위 기준 공통코드 ID';
COMMENT ON COLUMN tb_uom_position_standard.valid_from IS '적용 시작일';
COMMENT ON COLUMN tb_uom_position_standard.valid_to IS '적용 종료일';
COMMENT ON COLUMN tb_uom_position_standard.apply_status_code IS '적용 상태(DRAFT/PLANNED/ACTIVE/ENDED)';
COMMENT ON COLUMN tb_uom_position_standard.remark IS '비고';
COMMENT ON COLUMN tb_uom_position_standard.updated_reason IS '최종 변경 사유';
COMMENT ON COLUMN tb_uom_position_standard.version IS '동시 수정 확인 버전';
COMMENT ON COLUMN tb_uom_position_standard.created_at IS '최초 등록 일시';
COMMENT ON COLUMN tb_uom_position_standard.created_by IS '최초 등록자';
COMMENT ON COLUMN tb_uom_position_standard.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_uom_position_standard.updated_by IS '최종 수정자';
COMMENT ON TABLE tb_uom_position_standard_sys IS '직급·직책 기준 적용 시스템 매핑';
COMMENT ON COLUMN tb_uom_position_standard_sys.cmmn_code_id IS '공통코드 상세 ID';
COMMENT ON COLUMN tb_uom_position_standard_sys.sys_id IS '적용 시스템 ID';
COMMENT ON COLUMN tb_uom_position_standard_sys.created_at IS '등록 일시';
COMMENT ON COLUMN tb_uom_position_standard_sys.created_by IS '등록자';
COMMENT ON TABLE tb_uom_position_standard_his IS '인사 기준정보 변경 이력';
COMMENT ON COLUMN tb_uom_position_standard_his.history_id IS '변경 이력 ID(PK)';
COMMENT ON COLUMN tb_uom_position_standard_his.cmmn_code_id IS '공통코드 상세 ID(삭제 후에도 이력 유지)';
COMMENT ON COLUMN tb_uom_position_standard_his.category_code IS '기준 구분';
COMMENT ON COLUMN tb_uom_position_standard_his.code_val IS '기준 코드';
COMMENT ON COLUMN tb_uom_position_standard_his.action_code IS '변경 유형(CREATE/UPDATE/DELETE/USE/ORDER/DRAFT)';
COMMENT ON COLUMN tb_uom_position_standard_his.change_reason IS '변경 사유';
COMMENT ON COLUMN tb_uom_position_standard_his.before_data IS '변경 전 스냅샷(JSON)';
COMMENT ON COLUMN tb_uom_position_standard_his.after_data IS '변경 후 스냅샷(JSON)';
COMMENT ON COLUMN tb_uom_position_standard_his.changed_at IS '변경 일시';
COMMENT ON COLUMN tb_uom_position_standard_his.changed_by IS '변경자';
COMMENT ON TABLE tb_cmmn_msg IS '공통 메시지 관리';
COMMENT ON COLUMN tb_cmmn_msg.cmmn_msg_id IS '공통메시지 고유 식별자(PK)';
COMMENT ON COLUMN tb_cmmn_msg.sys_id IS '소속 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_cmmn_msg.msg_code IS '메시지 업무 코드(시스템·언어 코드 조합 중복 불가)';
COMMENT ON COLUMN tb_cmmn_msg.lang_code IS '메시지 언어 코드(예: ko, en)';
COMMENT ON COLUMN tb_cmmn_msg.msg_cntnt IS '해당 언어로 표시하는 안내·검증·오류 메시지 문구';
COMMENT ON COLUMN tb_cmmn_msg.msg_type_code IS '메시지 유형 코드(INFO: 안내, WARN: 경고, ERROR: 오류)';
COMMENT ON COLUMN tb_cmmn_msg.use_yn IS '메시지 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_cmmn_msg.created_at IS '메시지 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_cmmn_msg.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_cmmn_msg.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_cmmn_msg.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON TABLE tb_file_policy IS '파일 업로드 정책';
COMMENT ON COLUMN tb_file_policy.file_policy_id IS '파일 업로드 정책 고유 식별자(PK)';
COMMENT ON COLUMN tb_file_policy.sys_id IS '파일 정책 적용 시스템 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_file_policy.policy_code IS '파일 정책 업무 코드(시스템 내 중복 불가)';
COMMENT ON COLUMN tb_file_policy.policy_nm IS '파일 정책명';
COMMENT ON COLUMN tb_file_policy.max_file_size_bytes IS '업로드 파일 최대 허용 용량(단위: 바이트)';
COMMENT ON COLUMN tb_file_policy.max_file_count IS '업로드 최대 허용 파일 개수';
COMMENT ON COLUMN tb_file_policy.use_yn IS '파일 업로드 정책 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_file_policy.created_at IS '파일 업로드 정책 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_file_policy.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_file_policy.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_file_policy.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON TABLE tb_file_grp IS '파일 그룹';
COMMENT ON COLUMN tb_file_grp.file_grp_id IS '파일 그룹 고유 식별자(PK)';
COMMENT ON COLUMN tb_file_grp.sys_id IS '시스템 고유 식별자(tb_sys.sys_id 참조)';
COMMENT ON COLUMN tb_file_grp.ref_type IS '연결 업무 유형 코드(NOTICE, ORDER 등)';
COMMENT ON COLUMN tb_file_grp.ref_id IS '연결 업무 데이터 식별값';
COMMENT ON COLUMN tb_file_grp.created_at IS '최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_file_grp.created_by IS '최초 생성자 식별값';
COMMENT ON TABLE tb_file IS '파일 첨부 정보';
COMMENT ON COLUMN tb_file.file_id IS '첨부파일 고유 식별자(PK)';
COMMENT ON COLUMN tb_file.file_grp_id IS '소속 파일 그룹 식별자(tb_file_grp.file_grp_id 참조)';
COMMENT ON COLUMN tb_file.file_sort_ordr IS '동일 파일 그룹 내 표시 순서(오름차순)';
COMMENT ON COLUMN tb_file.orgnl_file_nm IS '사용자가 업로드한 원본 파일명';
COMMENT ON COLUMN tb_file.srvr_file_nm IS '파일 저장소에 실제 저장하는 서버 파일명';
COMMENT ON COLUMN tb_file.storage_provider IS '파일 저장소 유형(LOCAL, NAS, S3 등)';
COMMENT ON COLUMN tb_file.storage_key IS '저장소 내 고유 객체 키 또는 상대 경로';
COMMENT ON COLUMN tb_file.file_path IS '서버 물리 파일 저장 경로';
COMMENT ON COLUMN tb_file.file_sz_cnt IS '실제 저장 파일 크기(단위: 바이트)';
COMMENT ON COLUMN tb_file.file_extn IS '파일 확장자';
COMMENT ON COLUMN tb_file.mime_type IS '파일 MIME 타입';
COMMENT ON COLUMN tb_file.sha256_hash IS '파일 무결성 확인용 SHA-256 해시';
COMMENT ON COLUMN tb_file.file_status_code IS '파일 처리 상태 코드(ACTIVE, QUARANTINE, DELETED)';
COMMENT ON COLUMN tb_file.del_yn IS '파일 논리삭제 여부(Y: 삭제, N: 정상)';
COMMENT ON COLUMN tb_file.created_at IS '첨부파일 메타데이터 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_file.created_by IS '파일 등록자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_file.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_file.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_file.scan_status_code IS '악성코드 검사 상태(NONE 미검사, PENDING 대기, CLEAN 정상, INFECTED 감염)';
COMMENT ON COLUMN tb_file.thumb_path IS '썸네일 저장 경로(갤러리 사진·영상, 웹 루트 밖 상대 경로)';
COMMENT ON COLUMN tb_file.dwn_cnt IS '누적 다운로드 횟수';
COMMENT ON COLUMN tb_file.dwn_hist_json IS '최근 다운로드·반출 이력 JSON(감사 로그 연동 키, 개인정보 최소화)';
COMMENT ON TABLE tb_ntcn_tmpl IS '알림 템플릿 관리';
COMMENT ON COLUMN tb_ntcn_tmpl.ntcn_tmpl_id IS '알림 템플릿 고유 식별자(PK)';
COMMENT ON COLUMN tb_ntcn_tmpl.tmpl_code IS '알림 템플릿 업무 코드';
COMMENT ON COLUMN tb_ntcn_tmpl.tmpl_nm IS '알림 템플릿명';
COMMENT ON COLUMN tb_ntcn_tmpl.send_type_code IS '알림 발송 채널 코드(SMS: 문자, EMAIL: 이메일, PUSH: 푸시)';
COMMENT ON COLUMN tb_ntcn_tmpl.lang_code IS '템플릿 언어 코드(ko, en 등)';
COMMENT ON COLUMN tb_ntcn_tmpl.subject_tmpl IS '알림 제목 템플릿(이메일/푸시 제목용)';
COMMENT ON COLUMN tb_ntcn_tmpl.tmpl_cntnt IS '알림 본문 템플릿(치환 변수 문법 포함)';
COMMENT ON COLUMN tb_ntcn_tmpl.use_yn IS '알림 템플릿 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_ntcn_tmpl.created_at IS '알림 템플릿 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_ntcn_tmpl.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_ntcn_tmpl.updated_at IS '최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_ntcn_tmpl.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_ntcn_tmpl.urgent_yn IS '긴급 알림 여부';
COMMENT ON COLUMN tb_ntcn_tmpl.biz_cat_code IS '업무 분류(APPR 결재, ATT 근태, LEAVE 휴가, CAL 일정, SVC 서비스, STD 표준, BRD 게시판)';
COMMENT ON COLUMN tb_ntcn_tmpl.link_url_pat IS '알림 이동 링크 패턴(예: /user/apr/box-wait)';
COMMENT ON COLUMN tb_ntcn_tmpl.channel_body_json IS '채널별(WEB, MAIL, SMS, PUSH) 사용 여부·제목·본문·옵션 JSON(NULL 이면 send_type_code·subject_tmpl·tmpl_cntnt 단일 채널)';
COMMENT ON TABLE tb_ntcn_his IS '알림 발송 이력';
COMMENT ON COLUMN tb_ntcn_his.ntcn_his_id IS '알림 발송 이력 고유 식별자(PK)';
COMMENT ON COLUMN tb_ntcn_his.ntcn_tmpl_id IS '사용한 알림 템플릿 식별자(tb_ntcn_tmpl.ntcn_tmpl_id 참조)';
COMMENT ON COLUMN tb_ntcn_his.receiver_id IS '알림 수신 사용자 식별자(tb_user.user_id 참조)';
COMMENT ON COLUMN tb_ntcn_his.receiver_addr IS '수신자 주소(이메일 주소, 휴대폰 번호 또는 디바이스 토큰)';
COMMENT ON COLUMN tb_ntcn_his.send_type_code IS '실제 알림 발송 채널 코드(SMS, EMAIL, PUSH)';
COMMENT ON COLUMN tb_ntcn_his.send_status_code IS '알림 발송 상태 코드(SUCCESS, FAIL, PENDING)';
COMMENT ON COLUMN tb_ntcn_his.subject_snapshot IS '발송 시점 치환 완료된 제목 스냅샷';
COMMENT ON COLUMN tb_ntcn_his.content_snapshot IS '발송 시점 치환 완료된 본문 스냅샷';
COMMENT ON COLUMN tb_ntcn_his.request_id IS '외부 발송 연계 요청 추적 ID';
COMMENT ON COLUMN tb_ntcn_his.sent_at IS '실제 발송 완료 일시(밀리초)';
COMMENT ON COLUMN tb_ntcn_his.err_desc IS '알림 발송 실패 원인 또는 연계 오류 설명';
COMMENT ON COLUMN tb_ntcn_his.category_code IS '알림함 분류(APPROVAL/LEAVE/SERVICE/NOTICE/BOARD, 알림 설정 기준)';
COMMENT ON COLUMN tb_ntcn_his.link_path IS '알림함에서 이동할 앱 내부 경로(예: /portal/approval)';
COMMENT ON COLUMN tb_ntcn_his.read_at IS '수신자 확인 일시(NULL=미확인)';
COMMENT ON COLUMN tb_ntcn_his.created_at IS '알림 발송 이력 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_ntcn_his.created_by IS '알림 요청자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_ntcn_his.updated_at IS '발송 상태 등 최종 변경 일시(자동 갱신, 밀리초)';
COMMENT ON COLUMN tb_ntcn_his.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_ntcn_his.ref_doc_id IS '연계 원천 문서 ID(결재 문서·신청 번호 등)';
COMMENT ON COLUMN tb_sys_log.log_seq IS '통합 로그 일련번호(PK)';
COMMENT ON COLUMN tb_sys_log.sys_id IS '시스템 ID(tb_sys 참조)';
COMMENT ON COLUMN tb_sys_log.log_cat_cd IS '로그 분류(ACCESS 접속/PII 개인정보 접근/ERR 요청·오류/AUDIT 조치 이력/DEV_TRACE 개발 추적)';
COMMENT ON COLUMN tb_sys_log.log_type_code IS '분류별 구분(ERR: START/END/ERROR, ACCESS: LOGIN/LOGOUT, PII: VIEW/EXPORT 등, AUDIT: ACTION)';
COMMENT ON COLUMN tb_sys_log.user_id IS '대상 사용자 ID(tb_user 참조, 미등록 계정 로그인 실패 시 NULL)';
COMMENT ON COLUMN tb_sys_log.login_id IS '로그인 시도 계정 ID(ACCESS)';
COMMENT ON COLUMN tb_sys_log.menu_id IS '접근 메뉴 ID(PII)';
COMMENT ON COLUMN tb_sys_log.target_type IS '조회 대상 업무 유형(PII: USER/CUSTOMER 등)';
COMMENT ON COLUMN tb_sys_log.target_id IS '조회 대상 식별값(PII)';
COMMENT ON COLUMN tb_sys_log.purpose_desc IS '조회·다운로드 업무 목적(PII)';
COMMENT ON COLUMN tb_sys_log.result_code IS '처리 결과 코드(SUCCESS/FAIL, ACCESS·PII)';
COMMENT ON COLUMN tb_sys_log.trace_id IS '요청 추적 ID';
COMMENT ON COLUMN tb_sys_log.error_code IS '애플리케이션 오류 코드(ERR)';
COMMENT ON COLUMN tb_sys_log.exception_class IS '발생 예외 클래스명(ERR)';
COMMENT ON COLUMN tb_sys_log.req_url IS '요청 URL(ERR)';
COMMENT ON COLUMN tb_sys_log.http_method IS 'HTTP 메서드(ERR)';
COMMENT ON COLUMN tb_sys_log.http_status IS 'HTTP 응답 상태 코드(ERR)';
COMMENT ON COLUMN tb_sys_log.elapsed_ms IS '요청 처리 시간 ms(ERR)';
COMMENT ON COLUMN tb_sys_log.connect_ip IS '접속 클라이언트 IP';
COMMENT ON COLUMN tb_sys_log.user_agent IS '접속 User-Agent(ACCESS)';
COMMENT ON COLUMN tb_sys_log.log_cntnt IS '오류 상세·스택 추적 내용(ERR)';
COMMENT ON COLUMN tb_sys_log.process_status_code IS '조치 상태(OPEN/IN_PROGRESS/CLOSED/IGNORED, ERR·AUDIT)';
COMMENT ON COLUMN tb_sys_log.process_memo IS '운영자 조치 메모(ERR·AUDIT)';
COMMENT ON COLUMN tb_sys_log.action_version IS '조치 변경 버전(ERR 최신 버전, AUDIT 저장 버전)';
COMMENT ON COLUMN tb_sys_log.parent_log_seq IS '상위 로그 일련번호(AUDIT 조치 → ERR 오류 로그)';
COMMENT ON COLUMN tb_sys_log.created_at IS '기록 일시(밀리초)';
COMMENT ON COLUMN tb_sys_log.created_by IS '기록 주체 로그인 ID 또는 시스템 작업자';
COMMENT ON COLUMN tb_sys_log.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_sys_log.updated_by IS '최종 수정자';
COMMENT ON TABLE tb_user_author_his IS '사용자 권한 변경 이력';
COMMENT ON COLUMN tb_user_author_his.user_author_his_id IS '사용자 권한 변경 이력 ID(PK)';
COMMENT ON COLUMN tb_user_author_his.user_id IS '대상 사용자 ID';
COMMENT ON COLUMN tb_user_author_his.sys_id IS '시스템 ID';
COMMENT ON COLUMN tb_user_author_his.author_grp_id IS '권한그룹 ID';
COMMENT ON COLUMN tb_user_author_his.user_author_id IS '대상 매핑 ID(tb_user_author; 회수 시 삭제될 수 있어 FK 없음)';
COMMENT ON COLUMN tb_user_author_his.action_code IS '변경 유형(GRANT/UPDATE_PERIOD/REVOKE)';
COMMENT ON COLUMN tb_user_author_his.valid_from IS '변경 후 유효 시작일';
COMMENT ON COLUMN tb_user_author_his.valid_to IS '변경 후 유효 종료일';
COMMENT ON COLUMN tb_user_author_his.prev_valid_from IS '변경 전 유효 시작일(기간변경·회수 시)';
COMMENT ON COLUMN tb_user_author_his.prev_valid_to IS '변경 전 유효 종료일(기간변경·회수 시)';
COMMENT ON COLUMN tb_user_author_his.change_reason IS '변경 사유(요청 사유)';
COMMENT ON COLUMN tb_user_author_his.created_at IS '변경 처리 일시';
COMMENT ON COLUMN tb_user_author_his.created_by IS '변경 처리자 ID';
COMMENT ON TABLE tb_user_group IS '사용자그룹';
COMMENT ON COLUMN tb_user_group.user_group_id IS '사용자그룹 고유 식별자(PK)';
COMMENT ON COLUMN tb_user_group.group_code IS '그룹 업무 코드(전체 유일)';
COMMENT ON COLUMN tb_user_group.group_nm IS '화면에 표시하는 그룹명';
COMMENT ON COLUMN tb_user_group.group_type_code IS '그룹 유형 코드(업무/프로젝트/부서 등)';
COMMENT ON COLUMN tb_user_group.parent_group_id IS '상위 그룹 식별자(tb_user_group.user_group_id, 최상위는 NULL)';
COMMENT ON COLUMN tb_user_group.group_desc IS '그룹 설명';
COMMENT ON COLUMN tb_user_group.valid_from IS '그룹 적용 시작일';
COMMENT ON COLUMN tb_user_group.valid_to IS '그룹 적용 종료일(무기한은 NULL)';
COMMENT ON COLUMN tb_user_group.use_yn IS '그룹 사용 여부(Y: 사용, N: 미사용)';
COMMENT ON COLUMN tb_user_group.created_at IS '그룹 최초 생성 일시(밀리초)';
COMMENT ON COLUMN tb_user_group.created_by IS '최초 생성자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_user_group.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_user_group.updated_by IS '최종 수정자 로그인 ID 또는 시스템 작업자 식별값';
COMMENT ON COLUMN tb_user_group.biz_div_code IS '업무구분(FIN/SALE/PUR/LOGI/CS/HR 등)';
COMMENT ON COLUMN tb_user_group.sync_rule_json IS '인사연동(ORG) 편입규칙 JSON';
COMMENT ON COLUMN tb_user_group.last_sync_at IS '최근 동기화 일시';
COMMENT ON COLUMN tb_user_group.version IS '낙관적 잠금 버전(원스톱 저장·삭제·동기화)';
COMMENT ON TABLE tb_user_group_member IS '사용자그룹 구성원';
COMMENT ON COLUMN tb_user_group_member.user_group_member_id IS '그룹 구성원 ID(PK)';
COMMENT ON COLUMN tb_user_group_member.user_group_id IS '사용자그룹 ID';
COMMENT ON COLUMN tb_user_group_member.user_id IS '사용자 ID';
COMMENT ON COLUMN tb_user_group_member.group_role_code IS '그룹 내 역할 코드(OWNER/MANAGER/MEMBER)';
COMMENT ON COLUMN tb_user_group_member.valid_from IS '구성원 적용 시작일';
COMMENT ON COLUMN tb_user_group_member.valid_to IS '구성원 적용 종료일(종료 시 설정)';
COMMENT ON COLUMN tb_user_group_member.change_reason IS '최근 변경 사유';
COMMENT ON COLUMN tb_user_group_member.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_user_group_member.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_user_group_member.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_user_group_member.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_user_group_member.join_type_code IS '편입 구분(AUTO 인사연동 동기화, MAN 수동)';
COMMENT ON COLUMN tb_user_group_member.join_reason IS '편입 사유';
COMMENT ON TABLE tb_user_group_auth IS '사용자그룹 권한연계';
COMMENT ON COLUMN tb_user_group_auth.user_group_auth_id IS '그룹 권한연계 ID(PK)';
COMMENT ON COLUMN tb_user_group_auth.user_group_id IS '사용자그룹 ID';
COMMENT ON COLUMN tb_user_group_auth.author_grp_id IS '권한그룹 ID(tb_author_grp)';
COMMENT ON COLUMN tb_user_group_auth.data_scope_code IS '데이터 범위 코드(ALL/DEPT/SELF 등)';
COMMENT ON COLUMN tb_user_group_auth.valid_from IS '연계 적용 시작일';
COMMENT ON COLUMN tb_user_group_auth.valid_to IS '연계 적용 종료일(종료 시 설정)';
COMMENT ON COLUMN tb_user_group_auth.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_user_group_auth.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_user_group_auth.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_user_group_auth.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_file_policy_ext.file_policy_ext_id IS '파일 정책 허용 확장자 ID(PK)';
COMMENT ON COLUMN tb_file_policy_ext.file_policy_id IS '파일 정책 ID(tb_file_policy)';
COMMENT ON COLUMN tb_file_policy_ext.file_extn IS '허용 확장자(소문자, 점 제외)';
COMMENT ON COLUMN tb_file_policy_ext.mime_type IS '허용 MIME 타입(선택)';
COMMENT ON COLUMN tb_file_policy_ext.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_file_policy_ext.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_file_policy_ext.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_file_policy_ext.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_board.board_id IS '게시판 ID(PK)';
COMMENT ON COLUMN tb_board.sys_id IS '시스템 ID';
COMMENT ON COLUMN tb_board.board_code IS '게시판 코드';
COMMENT ON COLUMN tb_board.board_nm IS '게시판명';
COMMENT ON COLUMN tb_board.board_desc IS '게시판 설명';
COMMENT ON COLUMN tb_board.use_yn IS '사용 여부(Y/N)';
COMMENT ON COLUMN tb_board.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_board.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_board.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_board.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_board.board_type_code IS '게시판 유형(NOTICE 공지, GENERAL 일반, LIBRARY 자료, FAQ)';
COMMENT ON COLUMN tb_board.read_role_code IS '읽기 허용 역할 코드(NULL 이면 제한 없음)';
COMMENT ON COLUMN tb_board.write_role_code IS '쓰기 허용 역할 코드(NULL 이면 제한 없음)';
COMMENT ON COLUMN tb_board.top_pin_yn IS '상단 고정 사용 여부(Y/N)';
COMMENT ON COLUMN tb_board.cmt_use_yn IS '댓글 사용 여부(Y/N)';
COMMENT ON COLUMN tb_board.atch_use_yn IS '첨부파일 사용 여부(Y/N)';
COMMENT ON COLUMN tb_board.sort_ordr IS '정렬 순서';
COMMENT ON COLUMN tb_board.scope_type_code IS '공개 범위(ALL 전사, DEPT 부서)';
COMMENT ON COLUMN tb_board.owner_dept_id IS '운영(문의) 부서 ID(tb_dept)';
COMMENT ON COLUMN tb_board.approval_yn IS '게시 승인 필요 여부(Y/N)';
COMMENT ON COLUMN tb_board.file_biz_type IS '첨부 업로드 정책 업무유형';
COMMENT ON COLUMN tb_board.anon_yn IS '익명 작성 허용 여부(Y/N)';
COMMENT ON COLUMN tb_board.secret_allow_yn IS '비밀글 허용 여부(Y/N)';
COMMENT ON COLUMN tb_board.pin_max IS '상단 고정 상한(1~10)';
COMMENT ON COLUMN tb_board.new_days IS 'NEW 표시 일수(0~30)';
COMMENT ON COLUMN tb_board.category_grp_code IS '말머리 공통코드 그룹';
COMMENT ON COLUMN tb_board.category_req_yn IS '말머리 필수 여부(Y/N)';
COMMENT ON COLUMN tb_board.tpl_title IS '작성 양식 제목';
COMMENT ON COLUMN tb_board.tpl_body IS '작성 양식 본문(정제 HTML)';
COMMENT ON COLUMN tb_board_post.post_id IS '게시물 ID(PK)';
COMMENT ON COLUMN tb_board_post.board_id IS '게시판 ID';
COMMENT ON COLUMN tb_board_post.post_title IS '게시물 제목';
COMMENT ON COLUMN tb_board_post.post_cntnt IS '게시물 본문';
COMMENT ON COLUMN tb_board_post.author_id IS '작성자 사용자 ID';
COMMENT ON COLUMN tb_board_post.view_cnt IS '조회수';
COMMENT ON COLUMN tb_board_post.comment_cnt IS '댓글 수';
COMMENT ON COLUMN tb_board_post.post_status_code IS '게시물 상태(NORMAL/BLIND)';
COMMENT ON COLUMN tb_board_post.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_board_post.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_board_post.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_board_post.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_board_post.scope_code IS '공지 범위(ALL 전사, DEPT 부서)';
COMMENT ON COLUMN tb_board_post.target_dept_id IS '부서 공지 대상 부서 ID(tb_dept)';
COMMENT ON COLUMN tb_board_post.cat_nm IS '말머리(긴급·인사·IT·총무 등)';
COMMENT ON COLUMN tb_board_post.top_yn IS '상단 필독 고정 여부(Y/N)';
COMMENT ON COLUMN tb_board_post.urgent_yn IS '긴급·중요 배지 여부(Y/N)';
COMMENT ON COLUMN tb_board_post.post_start_date IS '게시 시작일';
COMMENT ON COLUMN tb_board_post.post_end_date IS '게시 종료일';
COMMENT ON COLUMN tb_board_post.file_grp_id IS '첨부파일 그룹 ID(tb_file_grp)';
COMMENT ON COLUMN tb_board_post.meta_json IS '부가정보 JSON(행사: 장소·일시, 갤러리: 행사일·장소·영상 여부, relEventId)';
COMMENT ON COLUMN tb_board_post.capacity_cnt IS '행사 모집 정원(NULL 이면 제한 없음, 선착순 신청 검증 기준)';
COMMENT ON COLUMN tb_board_post.prev_status_code IS '숨김·삭제 직전 상태(복구용)';
COMMENT ON COLUMN tb_board_post.mod_reason IS '관리자 마지막 조치 사유';
COMMENT ON COLUMN tb_board_post.mod_by IS '관리자 조치자 ID';
COMMENT ON COLUMN tb_board_post.mod_at IS '관리자 조치 일시';
COMMENT ON COLUMN tb_board_post.anon_yn IS '익명 작성 여부(작성 시점 고정)';
COMMENT ON COLUMN tb_board_comment.comment_id IS '댓글 ID';
COMMENT ON COLUMN tb_board_comment.post_id IS '게시물 ID';
COMMENT ON COLUMN tb_board_comment.author_id IS '작성자 사용자 ID';
COMMENT ON COLUMN tb_board_comment.comment_cntnt IS '댓글 내용';
COMMENT ON COLUMN tb_board_comment.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_board_comment.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_board_comment.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_board_comment.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_board_comment.use_yn IS '사용 여부(Y 정상, N 삭제)';
COMMENT ON COLUMN tb_board_comment.hide_yn IS '관리자 숨김 여부(Y/N)';
COMMENT ON COLUMN tb_board_comment.mod_reason IS '관리자 마지막 조치 사유';
COMMENT ON COLUMN tb_board_comment.mod_by IS '관리자 조치자 ID';
COMMENT ON COLUMN tb_board_comment.mod_at IS '관리자 조치 일시';
COMMENT ON TABLE tb_board_author IS '게시판 역할별 권한(읽기·쓰기·댓글·관리)';
COMMENT ON COLUMN tb_board_author.board_id IS '게시판 ID(PK, tb_board)';
COMMENT ON COLUMN tb_board_author.author_grp_id IS '권한그룹(역할) ID(PK, tb_author_grp)';
COMMENT ON COLUMN tb_board_author.read_yn IS '읽기 허용(Y/N)';
COMMENT ON COLUMN tb_board_author.write_yn IS '쓰기 허용(Y/N)';
COMMENT ON COLUMN tb_board_author.comment_yn IS '댓글 허용(Y/N)';
COMMENT ON COLUMN tb_board_author.manage_yn IS '관리 허용(Y/N, 게시물·댓글 조치)';
COMMENT ON COLUMN tb_board_author.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_board_author.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_board_author.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_board_author.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_personal_schedule.schedule_id IS '개인 일정 ID';
COMMENT ON COLUMN tb_personal_schedule.user_id IS '소유 사용자 ID';
COMMENT ON COLUMN tb_personal_schedule.kind IS '구분(EVENT/TODO)';
COMMENT ON COLUMN tb_personal_schedule.title IS '제목';
COMMENT ON COLUMN tb_personal_schedule.schedule_date IS '일정 날짜';
COMMENT ON COLUMN tb_personal_schedule.schedule_time IS '일정 시간';
COMMENT ON COLUMN tb_personal_schedule.memo IS '메모';
COMMENT ON COLUMN tb_personal_schedule.done_yn IS '완료 여부';
COMMENT ON COLUMN tb_personal_schedule.created_at IS '생성 일시';
COMMENT ON COLUMN tb_personal_schedule.created_by IS '생성자';
COMMENT ON COLUMN tb_personal_schedule.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_personal_schedule.updated_by IS '변경자';
COMMENT ON COLUMN tb_personal_schedule.dept_id IS '부서 일정의 소속 부서 ID(tb_dept, 개인 일정이면 NULL)';
COMMENT ON COLUMN tb_personal_schedule.rsv_id IS '동시 연동된 회의실 예약 ID(tb_meet_rsv)';
COMMENT ON COLUMN tb_biz_calendar.cal_id IS '공휴일 ID(PK)';
COMMENT ON COLUMN tb_biz_calendar.sys_id IS '시스템 ID';
COMMENT ON COLUMN tb_biz_calendar.cal_type_code IS '일정 구분(HOLIDAY/LEGAL_HOLIDAY/TEMPORARY_HOLIDAY/FISCAL/DEADLINE)';
COMMENT ON COLUMN tb_biz_calendar.cal_nm IS '일정명';
COMMENT ON COLUMN tb_biz_calendar.start_date IS '시작일';
COMMENT ON COLUMN tb_biz_calendar.end_date IS '종료일';
COMMENT ON COLUMN tb_biz_calendar.repeat_yn IS '매년 반복 여부(Y/N)';
COMMENT ON COLUMN tb_biz_calendar.remark IS '설명';
COMMENT ON COLUMN tb_biz_calendar.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_biz_calendar.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_biz_calendar.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_biz_calendar.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_category.category_id IS '분류 ID(PK)';
COMMENT ON COLUMN tb_category.sys_id IS '시스템 ID';
COMMENT ON COLUMN tb_category.category_code IS '분류 코드';
COMMENT ON COLUMN tb_category.parent_category_id IS '상위 분류 ID(최상위는 NULL)';
COMMENT ON COLUMN tb_category.category_nm IS '분류명';
COMMENT ON COLUMN tb_category.sort_ordr IS '같은 상위 안의 정렬 순서';
COMMENT ON COLUMN tb_category.use_yn IS '사용 여부(Y/N)';
COMMENT ON COLUMN tb_category.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_category.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_category.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_category.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_batch_job.job_id IS '배치 작업 ID(PK)';
COMMENT ON COLUMN tb_batch_job.sys_id IS '시스템 ID';
COMMENT ON COLUMN tb_batch_job.job_name IS '작업명(업무 키)';
COMMENT ON COLUMN tb_batch_job.cron_expr IS '실행 주기(Spring 6칸 크론식, NULL 이면 수동 전용. 과거 5칸 값은 조회 시 초 0 을 붙여 해석)';
COMMENT ON COLUMN tb_batch_job.job_desc IS '작업 설명';
COMMENT ON COLUMN tb_batch_job.use_yn IS '사용 여부(Y/N)';
COMMENT ON COLUMN tb_batch_job.last_run_at IS '최근 실행 일시(실행기가 기록)';
COMMENT ON COLUMN tb_batch_job.last_result_code IS '최근 실행 결과(SUCCESS/FAIL/NONE)';
COMMENT ON COLUMN tb_batch_job.run_requested_at IS '수동 실행 요청 일시(실행기가 처리 후 비움)';
COMMENT ON COLUMN tb_batch_job.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_batch_job.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_batch_job.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_batch_job.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_batch_job.job_nm IS '작업 표시명(NULL 이면 작업명 표시)';
COMMENT ON COLUMN tb_batch_job.biz_group_code IS '업무구분 코드(BATCH_BIZ_GRP, 기본 ETC)';
COMMENT ON COLUMN tb_batch_job.manual_run_yn IS '수동 실행 허용 여부(Y/N)';
COMMENT ON COLUMN tb_batch_job.param_schema_json IS '허용 실행 파라미터 정의(JSON 배열 name/type/required)';
COMMENT ON COLUMN tb_batch_job.version IS '낙관적 잠금 버전(수정 시 1 증가)';
COMMENT ON COLUMN tb_user_transfer.transfer_id IS '발령 ID(PK)';
COMMENT ON COLUMN tb_user_transfer.user_id IS '대상 사용자 ID';
COMMENT ON COLUMN tb_user_transfer.transfer_type_code IS '발령 구분(TRANSFER/CONCURRENT/DISPATCH)';
COMMENT ON COLUMN tb_user_transfer.effective_date IS '시행일';
COMMENT ON COLUMN tb_user_transfer.from_dept_id IS '이전 부서 ID';
COMMENT ON COLUMN tb_user_transfer.to_dept_id IS '이동 부서 ID';
COMMENT ON COLUMN tb_user_transfer.from_pos_nm IS '이전 직급명 스냅샷';
COMMENT ON COLUMN tb_user_transfer.to_pos_nm IS '이동 후 직급명 스냅샷';
COMMENT ON COLUMN tb_user_transfer.transfer_status_code IS '발령 상태(PLANNED 적용대기/DONE 적용완료/CANCELED 취소/FAILED 적용실패)';
COMMENT ON COLUMN tb_user_transfer.appt_no IS '발령번호(A+yyMM-순번, 인사발령 화면 등록 건만)';
COMMENT ON COLUMN tb_user_transfer.from_position_code IS '변경 전 직급 코드(적용 시점 값)';
COMMENT ON COLUMN tb_user_transfer.to_position_code IS '변경 후 직급 코드';
COMMENT ON COLUMN tb_user_transfer.from_duty_code IS '변경 전 직책 코드(적용 시점 값)';
COMMENT ON COLUMN tb_user_transfer.to_duty_code IS '변경 후 직책 코드';
COMMENT ON COLUMN tb_user_transfer.main_yn IS '원소속 여부(Y 원소속/N 겸직)';
COMMENT ON COLUMN tb_user_transfer.conc_end_date IS '겸직 종료 예정일(겸직 발령만)';
COMMENT ON COLUMN tb_user_transfer.after_user_status IS '변경 후 재직 상태(휴직 ON_LEAVE/복직 ACTIVE/퇴사 RETIRED)';
COMMENT ON COLUMN tb_user_transfer.conc_id IS '반영된 겸직 ID(tb_user_concurrent_post, 겸직·겸직해제 적용 결과)';
COMMENT ON COLUMN tb_user_transfer.src_type_code IS '원천(HR 인사DB 연계/LOCAL 수기)';
COMMENT ON COLUMN tb_user_transfer.source_appointment_id IS '인사 원천 발령 ID(HR 중복 수신 방지)';
COMMENT ON COLUMN tb_user_transfer.source_version IS '인사 원천 버전(오래된 이벤트 무시)';
COMMENT ON COLUMN tb_user_transfer.doc_no IS '근거번호(인사명령서 번호)';
COMMENT ON COLUMN tb_user_transfer.reason IS '발령 사유';
COMMENT ON COLUMN tb_user_transfer.cancel_reason IS '취소 사유';
COMMENT ON COLUMN tb_user_transfer.fail_reason IS '적용 실패 사유(배치·즉시적용 실패 시)';
COMMENT ON COLUMN tb_user_transfer.applied_at IS '적용 일시';
COMMENT ON COLUMN tb_user_transfer.applied_by IS '적용자 ID(배치는 SYSTEM)';
COMMENT ON COLUMN tb_user_transfer.version IS '낙관적 잠금 버전';
COMMENT ON COLUMN tb_user_transfer.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_user_transfer.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_user_transfer.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_user_transfer.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_master_change_his.change_his_id IS '기준정보 변경 이력 ID(PK)';
COMMENT ON COLUMN tb_master_change_his.target_code IS '대상 구분(CODE/POSITION/ORG 기준정보, USER 사용자, DEPT 조직 개편)';
COMMENT ON COLUMN tb_master_change_his.target_key IS '대상 키(예: 코드그룹.코드값, USER 는 로그인 ID, DEPT 는 부서 코드 스냅샷)';
COMMENT ON COLUMN tb_master_change_his.target_nm IS '대상 이름 스냅샷(DEPT 는 부서명)';
COMMENT ON COLUMN tb_master_change_his.ref_id IS '대상 행 PK(복원 시 사용, USER 는 사용자 ID, DEPT 는 부서 ID)';
COMMENT ON COLUMN tb_master_change_his.action_code IS '변경 유형(CODE 계열 CREATE/UPDATE/DELETE, USER REGISTER/MODIFY/LOCK/UNLOCK, DEPT CREATE/RENAME/MOVE/CLOSE)';
COMMENT ON COLUMN tb_master_change_his.before_val IS '변경 전 값(복원할 값)';
COMMENT ON COLUMN tb_master_change_his.after_val IS '변경 후 값(USER 는 변경 내용 요약, 개인정보 값 제외)';
COMMENT ON COLUMN tb_master_change_his.change_reason IS '변경 사유(DEPT)';
COMMENT ON COLUMN tb_master_change_his.connect_ip IS '처리 요청 IP(USER)';
COMMENT ON COLUMN tb_master_change_his.restored_yn IS '복원 처리 여부(Y/N)';
COMMENT ON COLUMN tb_master_change_his.restored_at IS '복원 일시';
COMMENT ON COLUMN tb_master_change_his.restored_by IS '복원자 ID';
COMMENT ON COLUMN tb_master_change_his.created_at IS '기록 일시';
COMMENT ON COLUMN tb_master_change_his.created_by IS '기록 주체 ID';
COMMENT ON COLUMN tb_ops_check.check_id IS '점검 항목 ID(PK)';
COMMENT ON COLUMN tb_ops_check.sys_id IS '시스템 ID';
COMMENT ON COLUMN tb_ops_check.check_code IS '점검 코드(업무 키)';
COMMENT ON COLUMN tb_ops_check.check_nm IS '점검명';
COMMENT ON COLUMN tb_ops_check.check_type_code IS '구분(BACKUP/INTEGRITY)';
COMMENT ON COLUMN tb_ops_check.schedule_desc IS '실행 주기 설명';
COMMENT ON COLUMN tb_ops_check.last_run_at IS '최근 실행 일시';
COMMENT ON COLUMN tb_ops_check.last_result_code IS '최근 결과(OK/WARN/NG/NONE)';
COMMENT ON COLUMN tb_ops_check.last_detail IS '최근 결과 상세';
COMMENT ON COLUMN tb_ops_check.run_requested_at IS '실행 요청 일시(백업 실행기가 처리 후 비움)';
COMMENT ON COLUMN tb_ops_check.use_yn IS '사용 여부(Y/N)';
COMMENT ON COLUMN tb_ops_check.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_ops_check.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_ops_check.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_ops_check.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_notice.notice_id IS '공지 ID(PK)';
COMMENT ON COLUMN tb_notice.sys_id IS '시스템 ID';
COMMENT ON COLUMN tb_notice.category_nm IS '공지 분류(전체 공지/시스템/인사/보안 등)';
COMMENT ON COLUMN tb_notice.notice_title IS '공지 제목';
COMMENT ON COLUMN tb_notice.notice_cntnt IS '공지 본문(텍스트)';
COMMENT ON COLUMN tb_notice.pin_yn IS '상단 고정 여부(Y/N)';
COMMENT ON COLUMN tb_notice.notice_status_code IS '게시 상태(DRAFT/PUBLISHED/HIDDEN/DELETED)';
COMMENT ON COLUMN tb_notice.view_cnt IS '조회수';
COMMENT ON COLUMN tb_notice.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_notice.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_notice.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_notice.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_notice.scope_code IS '공지 범위(ALL 전사, DEPT 부서 공지)';
COMMENT ON COLUMN tb_notice.target_dept_id IS '부서 공지 대상 부서 ID(tb_dept, scope_code=DEPT 일 때 필수)';
COMMENT ON COLUMN tb_notice.publish_from IS '게시 시작 일시(KST, NULL 이면 임시저장)';
COMMENT ON COLUMN tb_notice.publish_to IS '게시 종료 일시(KST, NULL 이면 무기한)';
COMMENT ON COLUMN tb_notice.pin_ordr IS '상단 고정 순서(1~5)';
COMMENT ON COLUMN tb_notice.pin_to IS '상단 고정 종료 일시(NULL 이면 게시 종료까지)';
COMMENT ON COLUMN tb_notice.notify_yn IS '게시 시 웹 알림 발송 요청 여부(Y/N)';
COMMENT ON COLUMN tb_notice.notified_at IS '웹 알림 발송 일시(중복 발송 방지)';
COMMENT ON COLUMN tb_notice.prev_status_code IS '숨김·삭제 직전 상태(복구용)';
COMMENT ON COLUMN tb_notice.mod_reason IS '최근 조치 사유';
COMMENT ON COLUMN tb_notice.post_dept_id IS '게시부서 ID(tb_dept)';
COMMENT ON TABLE tb_notice_target IS '공지 공개 대상 부서(부서 공지 다중 대상)';
COMMENT ON COLUMN tb_notice_target.notice_id IS '공지 ID(PK, tb_notice)';
COMMENT ON COLUMN tb_notice_target.dept_id IS '대상 부서 ID(PK, tb_dept)';
COMMENT ON COLUMN tb_notice_target.include_sub_yn IS '하위 부서 포함(Y/N)';
COMMENT ON COLUMN tb_notice_target.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_notice_target.created_by IS '최초 생성자 ID';
COMMENT ON TABLE tb_notice_read IS '공지 열람 기록(사용자별 1행)';
COMMENT ON COLUMN tb_notice_read.notice_id IS '공지 ID(PK, tb_notice)';
COMMENT ON COLUMN tb_notice_read.user_id IS '열람 사용자 ID(PK, tb_user)';
COMMENT ON COLUMN tb_notice_read.first_read_at IS '첫 열람 일시';
COMMENT ON COLUMN tb_notice_read.last_read_at IS '마지막 열람 일시';
COMMENT ON COLUMN tb_notice_read.read_cnt IS '열람 횟수';
COMMENT ON COLUMN tb_notice.urgent_yn IS '긴급·중요 배지 여부(Y/N)';
COMMENT ON COLUMN tb_notice.post_start_date IS '게시 시작일(NULL 이면 즉시)';
COMMENT ON COLUMN tb_notice.post_end_date IS '게시 종료일(NULL 이면 계속)';
COMMENT ON COLUMN tb_notice.file_grp_id IS '첨부파일 그룹 ID(tb_file_grp)';
COMMENT ON COLUMN tb_aprv_doc.aprv_doc_id IS '결재 문서 ID(PK)';
COMMENT ON COLUMN tb_aprv_doc.aprv_type_code IS '결재 유형(AUTH/WORK/ETC)';
COMMENT ON COLUMN tb_aprv_doc.resource_type IS '연결 업무 리소스 유형';
COMMENT ON COLUMN tb_aprv_doc.resource_id IS '연결 업무 리소스 식별자';
COMMENT ON COLUMN tb_aprv_doc.title IS '문서 제목';
COMMENT ON COLUMN tb_aprv_doc.content IS '문서 본문(HTML/JSON/텍스트)';
COMMENT ON COLUMN tb_aprv_doc.urgent_yn IS '긴급 여부(Y/N)';
COMMENT ON COLUMN tb_aprv_doc.status_code IS '상태(DRAFT 임시, PROGRESS 진행, APPROVED 승인, REJECTED 반려, CANCEL 회수)';
COMMENT ON COLUMN tb_aprv_doc.drafter_id IS '기안자 사용자 ID';
COMMENT ON COLUMN tb_aprv_doc.version IS '낙관적 잠금 버전';
COMMENT ON COLUMN tb_aprv_doc.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_aprv_doc.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_aprv_doc.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_aprv_doc.updated_by IS '최종 변경자 ID';
COMMENT ON COLUMN tb_aprv_doc.form_id IS '결재 양식 ID(tb_aprv_form, 양식 없이 기안하면 NULL)';
COMMENT ON COLUMN tb_aprv_doc.doc_no IS '공식 문서번호(최종 승인 시 자동 채번)';
COMMENT ON COLUMN tb_aprv_doc.draft_dept_id IS '기안 부서 ID(tb_dept, 겸직 부서 반영)';
COMMENT ON COLUMN tb_aprv_doc.file_grp_id IS '첨부파일 그룹 ID(tb_file_grp)';
COMMENT ON COLUMN tb_aprv_doc.draft_dt IS '상신 일시';
COMMENT ON COLUMN tb_aprv_doc.comp_dt IS '최종 승인/반려 일시';
COMMENT ON COLUMN tb_aprv_doc.form_data_json IS '연동 업무 데이터 JSON(휴가일수·금액 등)';
COMMENT ON COLUMN tb_aprv_doc.curr_step_no IS '현재 결재 대기 순번(step_no, 완료 문서는 마지막 처리 순번)';
COMMENT ON COLUMN tb_aprv_doc.tot_step_cnt IS '전체 결재 단계 수(참조 제외 마지막 step_no)';
COMMENT ON COLUMN tb_aprv_line.aprv_line_id IS '결재선 ID(PK)';
COMMENT ON COLUMN tb_aprv_line.aprv_doc_id IS '결재 문서 ID';
COMMENT ON COLUMN tb_aprv_line.approver_id IS '결재자 사용자 ID';
COMMENT ON COLUMN tb_aprv_line.step_no IS '결재 순서';
COMMENT ON COLUMN tb_aprv_line.decision_code IS '결재 결과(APPROVE/REJECT)';
COMMENT ON COLUMN tb_aprv_line.decision_comment IS '결재 의견';
COMMENT ON COLUMN tb_aprv_line.decided_at IS '결재 처리 일시';
COMMENT ON COLUMN tb_aprv_line.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_aprv_line.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_aprv_line.appr_stat_code IS '처리 상태(READY 예정, WAIT 대기, APPR 승인, REJ 반려, SKIP 전결생략)';
COMMENT ON COLUMN tb_aprv_line.proxy_yn IS '대결 처리 여부(Y/N, Y 이면 act_user_id 가 대결자)';
COMMENT ON COLUMN tb_aprv_line.delegate_yn IS '전결 처리 여부(Y/N)';
COMMENT ON COLUMN tb_aprv_line.read_yn IS '열람 여부(Y/N, 참조함 관리)';
COMMENT ON COLUMN tb_aprv_line.appr_type_code IS '유형(DRAFT 기안, REVIEW 검토, AGREE 합의, APPR 결재, CC 참조)';
COMMENT ON COLUMN tb_aprv_line.act_user_id IS '실제 처리자 ID(대결 시 대결자, tb_user)';
COMMENT ON COLUMN tb_aprv_line.appr_dept_nm IS '기안 시점 부서명 스냅샷';
COMMENT ON COLUMN tb_aprv_line.appr_pos_nm IS '기안 시점 직책명 스냅샷';
COMMENT ON COLUMN tb_user_leave.leave_id IS '휴직·퇴사 신청 ID(PK)';
COMMENT ON COLUMN tb_user_leave.user_id IS '대상 사원 ID';
COMMENT ON COLUMN tb_user_leave.leave_type_code IS '신청 구분(LEAVE 휴직/RETURN 복직/RESIGN 퇴사)';
COMMENT ON COLUMN tb_user_leave.reason_code IS '사유 코드(휴직 사유·퇴사 사유)';
COMMENT ON COLUMN tb_user_leave.reason_dtl IS '사유 상세';
COMMENT ON COLUMN tb_user_leave.start_date IS '시작일(휴직 시작일/복직일/퇴사일)';
COMMENT ON COLUMN tb_user_leave.end_date IS '종료 예정일(휴직만)';
COMMENT ON COLUMN tb_user_leave.status_code IS '처리 상태(REQUESTED/APPROVED/REJECTED/CANCELED)';
COMMENT ON COLUMN tb_user_leave.decided_at IS '승인·반려·취소 처리 일시';
COMMENT ON COLUMN tb_user_leave.decided_by IS '처리자 ID';
COMMENT ON COLUMN tb_user_leave.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_user_leave.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_user_leave.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_user_leave.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_doc_document.scope_code IS '문서 범위(MY 내 문서, DEPT 부서 문서, SHARE 공유 문서)';
COMMENT ON COLUMN tb_doc_document.dept_id IS '부서 문서의 소속 부서 ID(tb_dept)';
COMMENT ON COLUMN tb_doc_document.file_grp_id IS '공통 파일 그룹 ID(tb_file_grp, 1:1 연결 시)';
COMMENT ON COLUMN tb_doc_document.folder_path IS '폴더 경로(예: /02.WCPS 구축산출물/화면정의서, NULL 이면 최상위)';
COMMENT ON COLUMN tb_doc_document.tag_txt IS '검색 해시태그(예: #ERD,#DB설계)';
COMMENT ON COLUMN tb_doc_document.sec_grade_code IS '보안 등급(NORMAL 일반, CONFIDENTIAL 부서 대외비)';
COMMENT ON COLUMN tb_doc_document.share_json IS '부서 단위 공유 대상·권한 JSON(개인 공유는 tb_doc_share)';
COMMENT ON COLUMN tb_doc_document.use_yn IS '사용 여부(삭제 시 N 논리 삭제)';
COMMENT ON COLUMN tb_attendance.attendance_id IS '근태 ID(PK)';
COMMENT ON COLUMN tb_attendance.user_id IS '사용자 ID';
COMMENT ON COLUMN tb_attendance.work_date IS '근무일';
COMMENT ON COLUMN tb_attendance.check_in_at IS '출근 일시';
COMMENT ON COLUMN tb_attendance.check_out_at IS '퇴근 일시';
COMMENT ON COLUMN tb_attendance.status_code IS '상태(NORMAL 정상/LATE 지각/EARLY_LEAVE 조퇴/OVERTIME 연장/OUTSIDE 외근)';
COMMENT ON COLUMN tb_attendance.base_min IS '기본 인정 근무시간(분, 점심 휴게 공제 후)';
COMMENT ON COLUMN tb_attendance.ext_min IS '연장·휴일 인정 근무시간(분, 승인된 연장근무 반영)';
COMMENT ON COLUMN tb_attendance.remark IS '근태 비고·외근지 요약';
COMMENT ON COLUMN tb_attendance.created_at IS '생성 일시';
COMMENT ON COLUMN tb_attendance.created_by IS '생성자';
COMMENT ON COLUMN tb_attendance.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_attendance.updated_by IS '변경자';
COMMENT ON COLUMN tb_attendance.in_ip IS '출근 접속 IP(사내망 출퇴근 증적)';
COMMENT ON COLUMN tb_attendance.out_ip IS '퇴근 접속 IP';
COMMENT ON COLUMN tb_leave_balance.balance_id IS '연차 잔여 ID(PK)';
COMMENT ON COLUMN tb_leave_balance.user_id IS '사용자 ID';
COMMENT ON COLUMN tb_leave_balance.leave_year IS '대상 연도';
COMMENT ON COLUMN tb_leave_balance.total_days IS '부여 일수';
COMMENT ON COLUMN tb_leave_balance.used_days IS '사용(승인) 일수';
COMMENT ON COLUMN tb_leave_balance.created_at IS '생성 일시';
COMMENT ON COLUMN tb_leave_balance.created_by IS '생성자';
COMMENT ON COLUMN tb_leave_balance.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_leave_balance.updated_by IS '변경자';
COMMENT ON COLUMN tb_leave_request.leave_req_id IS '휴가 신청 ID(PK)';
COMMENT ON COLUMN tb_leave_request.user_id IS '신청자 사용자 ID';
COMMENT ON COLUMN tb_leave_request.rec_type_code IS '레코드 구분(LEAVE 휴가, OVERTIME 연장·휴일근무, OUTSIDE 외근)';
COMMENT ON COLUMN tb_leave_request.leave_type_code IS '세부유형(ANNUAL/HALF_AM/HALF_PM, 연장 OT_WEEK 평일·OT_HOLI 휴일, 외근 OUT_DAY)';
COMMENT ON COLUMN tb_leave_request.start_date IS '시작일';
COMMENT ON COLUMN tb_leave_request.end_date IS '종료일';
COMMENT ON COLUMN tb_leave_request.start_hm IS '시작 시각(HHMM, 연장·외근)';
COMMENT ON COLUMN tb_leave_request.end_hm IS '종료 시각(HHMM, 연장·외근)';
COMMENT ON COLUMN tb_leave_request.leave_days IS '차감 일수(주말·공휴일 제외, 반차 0.5, 연장·외근은 0)';
COMMENT ON COLUMN tb_leave_request.req_qty IS '신청량(연장·외근 시간)';
COMMENT ON COLUMN tb_leave_request.place_txt IS '외근지 및 방문 목적(외근 필수)';
COMMENT ON COLUMN tb_leave_request.aprv_doc_id IS '연계 전자결재 문서 ID(tb_aprv_doc)';
COMMENT ON COLUMN tb_leave_request.reason IS '사유';
COMMENT ON COLUMN tb_leave_request.status_code IS '상태(REQUESTED/APPROVED/REJECTED/CANCELED)';
COMMENT ON COLUMN tb_leave_request.decided_by IS '처리자 로그인 ID';
COMMENT ON COLUMN tb_leave_request.decided_at IS '처리 일시';
COMMENT ON COLUMN tb_leave_request.decision_comment IS '처리 의견(반려 사유)';
COMMENT ON COLUMN tb_leave_request.created_at IS '생성 일시';
COMMENT ON COLUMN tb_leave_request.created_by IS '생성자';
COMMENT ON COLUMN tb_leave_request.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_leave_request.updated_by IS '변경자';
COMMENT ON COLUMN tb_std_domain.domain_id IS '표준 도메인 ID(PK)';
COMMENT ON COLUMN tb_std_domain.domain_name IS '도메인명(예: 사용자명)';
COMMENT ON COLUMN tb_std_domain.data_type IS '데이터 타입(VARCHAR/CHAR/INT/BIGINT/DECIMAL/DATE/DATETIME)';
COMMENT ON COLUMN tb_std_domain.data_length IS '길이(문자·숫자 정밀도)';
COMMENT ON COLUMN tb_std_domain.decimal_len IS '소수 자릿수';
COMMENT ON COLUMN tb_std_domain.description IS '설명';
COMMENT ON COLUMN tb_std_domain.use_yn IS '사용 여부';
COMMENT ON COLUMN tb_std_domain.created_at IS '생성 일시';
COMMENT ON COLUMN tb_std_domain.created_by IS '생성자';
COMMENT ON COLUMN tb_std_domain.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_std_domain.updated_by IS '변경자';
COMMENT ON COLUMN tb_std_domain.dom_grp_code IS '표준 도메인 그룹(명칭, 코드, 일자 등)';
COMMENT ON COLUMN tb_std_word.word_id IS '표준 단어 ID(PK)';
COMMENT ON COLUMN tb_std_word.word_name IS '단어(한글)';
COMMENT ON COLUMN tb_std_word.word_eng IS '영문명';
COMMENT ON COLUMN tb_std_word.abbr IS '영문 약어(컬럼명 조합에 사용)';
COMMENT ON COLUMN tb_std_word.description IS '설명';
COMMENT ON COLUMN tb_std_word.use_yn IS '사용 여부';
COMMENT ON COLUMN tb_std_word.created_at IS '생성 일시';
COMMENT ON COLUMN tb_std_word.created_by IS '생성자';
COMMENT ON COLUMN tb_std_word.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_std_word.updated_by IS '변경자';
COMMENT ON COLUMN tb_std_term.term_id IS '표준 용어 ID(PK)';
COMMENT ON COLUMN tb_std_term.term_name IS '용어(한글, 예: 사용자명)';
COMMENT ON COLUMN tb_std_term.term_eng IS '컬럼명(영문 소문자·밑줄, 예: user_nm)';
COMMENT ON COLUMN tb_std_term.domain_id IS '표준 도메인 ID';
COMMENT ON COLUMN tb_std_term.description IS '업무 정의';
COMMENT ON COLUMN tb_std_term.usage_note IS '사용처 메모';
COMMENT ON COLUMN tb_std_term.use_yn IS '사용 여부';
COMMENT ON COLUMN tb_std_term.created_at IS '생성 일시';
COMMENT ON COLUMN tb_std_term.created_by IS '생성자';
COMMENT ON COLUMN tb_std_term.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_std_term.updated_by IS '변경자';
COMMENT ON COLUMN tb_std_term_word.term_id IS '표준 용어 ID';
COMMENT ON COLUMN tb_std_term_word.word_id IS '표준 단어 ID';
COMMENT ON COLUMN tb_std_term_word.word_seq IS '용어 내 단어 순서';
COMMENT ON COLUMN tb_std_term_word.created_at IS '생성 일시';
COMMENT ON COLUMN tb_std_request.req_id IS '표준 신청 ID(PK)';
COMMENT ON COLUMN tb_std_request.requester_id IS '신청자 사용자 ID';
COMMENT ON COLUMN tb_std_request.req_type_code IS '신청 유형(TERM/DOMAIN)';
COMMENT ON COLUMN tb_std_request.req_name IS '신청 용어명 또는 도메인명';
COMMENT ON COLUMN tb_std_request.req_eng IS '신청 컬럼명(TERM 일 때)';
COMMENT ON COLUMN tb_std_request.domain_id IS '기존 도메인 ID(TERM 이 기존 도메인을 쓸 때)';
COMMENT ON COLUMN tb_std_request.data_type IS '데이터 타입(DOMAIN 일 때)';
COMMENT ON COLUMN tb_std_request.data_length IS '길이(DOMAIN 일 때)';
COMMENT ON COLUMN tb_std_request.decimal_len IS '소수 자릿수(DOMAIN 일 때)';
COMMENT ON COLUMN tb_std_request.description IS '업무 정의(신청자·업무 담당자가 입력)';
COMMENT ON COLUMN tb_std_request.status_code IS '상태(REQUESTED/SUPPLEMENT/APPROVED/REJECTED)';
COMMENT ON COLUMN tb_std_request.review_comment IS '검토 의견(보완 요청·반려 사유)';
COMMENT ON COLUMN tb_std_request.reviewed_by IS '검토자 로그인 ID';
COMMENT ON COLUMN tb_std_request.reviewed_at IS '검토 일시';
COMMENT ON COLUMN tb_std_request.applied_term_id IS '승인되어 등록된 표준 용어 ID';
COMMENT ON COLUMN tb_std_request.assignee_id IS '지정된 업무 담당자 사용자 ID(NULL=데이터 표준 담당자 누구나)';
COMMENT ON COLUMN tb_std_request.created_at IS '생성 일시';
COMMENT ON COLUMN tb_std_request.created_by IS '생성자';
COMMENT ON COLUMN tb_std_request.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_std_request.updated_by IS '변경자';
COMMENT ON COLUMN tb_dev_doc.doc_id IS '개발 문서 ID(PK)';
COMMENT ON COLUMN tb_dev_doc.doc_type_code IS '문서 유형(FUNC 기능·화면/IF 인터페이스/UI_KIT 공통 예제/GUIDE 가이드)';
COMMENT ON COLUMN tb_dev_doc.doc_code IS '문서 코드(기능 ID·화면 ID·인터페이스 ID 등)';
COMMENT ON COLUMN tb_dev_doc.title IS '제목';
COMMENT ON COLUMN tb_dev_doc.summary IS '요약';
COMMENT ON COLUMN tb_dev_doc.content IS '본문(일반 텍스트)';
COMMENT ON COLUMN tb_dev_doc.screen_code IS '관련 화면 코드';
COMMENT ON COLUMN tb_dev_doc.api_path IS '관련 API 경로';
COMMENT ON COLUMN tb_dev_doc.source_path IS '소스 위치(저장소 상대 경로)';
COMMENT ON COLUMN tb_dev_doc.sort_ordr IS '정렬 순서';
COMMENT ON COLUMN tb_dev_doc.use_yn IS '사용 여부';
COMMENT ON COLUMN tb_dev_doc.created_at IS '생성 일시';
COMMENT ON COLUMN tb_dev_doc.created_by IS '생성자';
COMMENT ON COLUMN tb_dev_doc.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_dev_doc.updated_by IS '변경자';
COMMENT ON COLUMN tb_dev_task.task_id IS '개발 할 일 ID(PK)';
COMMENT ON COLUMN tb_dev_task.assignee_id IS '담당 사용자 ID';
COMMENT ON COLUMN tb_dev_task.task_type_code IS '유형(TASK 작업/DEFECT 결함/PR_REVIEW PR 검토/STD_SUPPLEMENT 표준 신청 보완)';
COMMENT ON COLUMN tb_dev_task.title IS '제목';
COMMENT ON COLUMN tb_dev_task.status_code IS '상태(TODO/IN_PROGRESS/DONE)';
COMMENT ON COLUMN tb_dev_task.due_date IS '기한';
COMMENT ON COLUMN tb_dev_task.ref_note IS '참조(PR 번호·결함 번호·표준 신청 ID 등)';
COMMENT ON COLUMN tb_dev_task.created_at IS '생성 일시';
COMMENT ON COLUMN tb_dev_task.created_by IS '생성자';
COMMENT ON COLUMN tb_dev_task.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_dev_task.updated_by IS '변경자';
COMMENT ON COLUMN tb_dev_task.menu_id IS '관련 화면(메뉴) ID(tb_menu)';
COMMENT ON COLUMN tb_dev_milestone.ms_id IS '개발 일정 ID(PK)';
COMMENT ON COLUMN tb_dev_milestone.project_name IS '프로젝트명';
COMMENT ON COLUMN tb_dev_milestone.ms_type_code IS '유형(DEV_DONE 개발 완료/INTEGRATION_TEST 통합테스트/REVIEW 검수/DEPLOY 배포)';
COMMENT ON COLUMN tb_dev_milestone.title IS '제목';
COMMENT ON COLUMN tb_dev_milestone.ms_date IS '일정일';
COMMENT ON COLUMN tb_dev_milestone.status_code IS '상태(PLANNED/DONE)';
COMMENT ON COLUMN tb_dev_milestone.created_at IS '생성 일시';
COMMENT ON COLUMN tb_dev_milestone.created_by IS '생성자';
COMMENT ON COLUMN tb_dev_milestone.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_dev_milestone.updated_by IS '변경자';
COMMENT ON COLUMN tb_dev_milestone.start_date IS '시작일(ms_date 는 종료·기준일)';
COMMENT ON COLUMN tb_dev_milestone.end_date IS '종료일';
COMMENT ON COLUMN tb_dev_milestone.ms_desc IS '마일스톤 설명';
COMMENT ON COLUMN tb_dev_build.build_id IS '빌드 이력 ID(PK)';
COMMENT ON COLUMN tb_dev_build.project_name IS '프로젝트명';
COMMENT ON COLUMN tb_dev_build.build_no IS '빌드 번호';
COMMENT ON COLUMN tb_dev_build.status_code IS '상태(SUCCESS/FAILED/RUNNING)';
COMMENT ON COLUMN tb_dev_build.finished_at IS '종료 일시';
COMMENT ON COLUMN tb_dev_build.detail IS '요약(실패 원인 등)';
COMMENT ON COLUMN tb_dev_build.created_at IS '생성 일시';
COMMENT ON COLUMN tb_dev_build.created_by IS '생성자';
COMMENT ON COLUMN tb_dev_build.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_dev_build.updated_by IS '변경자';
COMMENT ON COLUMN tb_dev_build.env_code IS '환경(DEV, STG)';
COMMENT ON COLUMN tb_dev_build.branch_nm IS '브랜치명';
COMMENT ON COLUMN tb_dev_build.commit_sha IS '커밋 SHA';
COMMENT ON COLUMN tb_user_concurrent_post.conc_id IS '겸직 ID(PK)';
COMMENT ON COLUMN tb_user_concurrent_post.user_id IS '사용자 ID';
COMMENT ON COLUMN tb_user_concurrent_post.dept_id IS '겸직 부서 ID';
COMMENT ON COLUMN tb_user_concurrent_post.duty_code IS '겸직 직책 코드(공통코드 DUTY_CODE 값)';
COMMENT ON COLUMN tb_user_concurrent_post.start_date IS '적용 시작일';
COMMENT ON COLUMN tb_user_concurrent_post.end_date IS '적용 종료일(없으면 계속)';
COMMENT ON COLUMN tb_user_concurrent_post.remark IS '비고';
COMMENT ON COLUMN tb_user_concurrent_post.use_yn IS '사용 여부(삭제 시 N)';
COMMENT ON COLUMN tb_user_concurrent_post.created_at IS '생성 일시';
COMMENT ON COLUMN tb_user_concurrent_post.created_by IS '생성자';
COMMENT ON COLUMN tb_user_concurrent_post.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_user_concurrent_post.updated_by IS '변경자';
COMMENT ON COLUMN tb_dept_manager.manager_id IS '부서 책임자 ID(PK)';
COMMENT ON COLUMN tb_dept_manager.dept_id IS '부서 ID';
COMMENT ON COLUMN tb_dept_manager.user_id IS '책임자 사용자 ID';
COMMENT ON COLUMN tb_dept_manager.manager_type_code IS '구분(HEAD 부서장/DEPUTY 부책임자/CHARGE 담당자)';
COMMENT ON COLUMN tb_dept_manager.start_date IS '지정 시작일';
COMMENT ON COLUMN tb_dept_manager.end_date IS '지정 종료일(없으면 계속)';
COMMENT ON COLUMN tb_dept_manager.use_yn IS '사용 여부(해제 시 N)';
COMMENT ON COLUMN tb_dept_manager.created_at IS '생성 일시';
COMMENT ON COLUMN tb_dept_manager.created_by IS '생성자';
COMMENT ON COLUMN tb_dept_manager.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_dept_manager.updated_by IS '변경자';
COMMENT ON COLUMN tb_faq.faq_id IS 'FAQ ID(PK)';
COMMENT ON COLUMN tb_faq.category_code IS '분류(HR 인사·복무/GA 총무·복지/IT IT·계정·장비/APR 결재·문서/STD 데이터표준/SEC 정보보안)';
COMMENT ON COLUMN tb_faq.question IS '질문';
COMMENT ON COLUMN tb_faq.answer IS '답변(일반 텍스트)';
COMMENT ON COLUMN tb_faq.sort_ordr IS '정렬 순서';
COMMENT ON COLUMN tb_faq.view_cnt IS '조회수';
COMMENT ON COLUMN tb_faq.use_yn IS '사용 여부(삭제 시 N)';
COMMENT ON COLUMN tb_faq.created_at IS '생성 일시';
COMMENT ON COLUMN tb_faq.created_by IS '생성자';
COMMENT ON COLUMN tb_faq.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_faq.updated_by IS '변경자';
COMMENT ON COLUMN tb_banner.banner_id IS '배너·팝업 ID(PK)';
COMMENT ON COLUMN tb_banner.banner_type_code IS '유형(BANNER 배너/POPUP 팝업)';
COMMENT ON COLUMN tb_banner.position_code IS '게시 위치(HOME_TOP/HOME_MAIN/POPUP_CENTER)';
COMMENT ON COLUMN tb_banner.title IS '제목';
COMMENT ON COLUMN tb_banner.content IS '내용·대체 텍스트(일반 텍스트)';
COMMENT ON COLUMN tb_banner.link_url IS '이동 주소(앱 내부 경로 또는 https 주소)';
COMMENT ON COLUMN tb_banner.image_file_id IS '이미지 파일 ID(tb_file)';
COMMENT ON COLUMN tb_banner.start_date IS '노출 시작일';
COMMENT ON COLUMN tb_banner.end_date IS '노출 종료일';
COMMENT ON COLUMN tb_banner.sort_ordr IS '표시 순서';
COMMENT ON COLUMN tb_banner.use_yn IS '사용 여부(삭제 시 N)';
COMMENT ON COLUMN tb_banner.created_at IS '생성 일시';
COMMENT ON COLUMN tb_banner.created_by IS '생성자';
COMMENT ON COLUMN tb_banner.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_banner.updated_by IS '변경자';
COMMENT ON COLUMN tb_batch_run.run_id IS '배치 실행 이력 ID(PK)';
COMMENT ON COLUMN tb_batch_run.job_id IS '배치 작업 ID';
COMMENT ON COLUMN tb_batch_run.status_code IS '상태(SUCCESS/FAILED/RUNNING/RETRY_REQUESTED)';
COMMENT ON COLUMN tb_batch_run.started_at IS '시작 일시';
COMMENT ON COLUMN tb_batch_run.finished_at IS '종료 일시';
COMMENT ON COLUMN tb_batch_run.message IS '결과 메시지(실패 원인 등)';
COMMENT ON COLUMN tb_batch_run.retry_of_run_id IS '재처리 대상 실행 이력 ID';
COMMENT ON COLUMN tb_batch_run.created_at IS '생성 일시';
COMMENT ON COLUMN tb_batch_run.created_by IS '생성자';
COMMENT ON COLUMN tb_batch_run.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_batch_run.updated_by IS '변경자';
COMMENT ON COLUMN tb_batch_run.trigger_type_code IS '실행 유형(SCHEDULE/MANUAL/RERUN)';
COMMENT ON COLUMN tb_batch_run.job_params_json IS '실행 파라미터 사본(JSON, 표시용)';
COMMENT ON COLUMN tb_batch_run.reason IS '수동 실행·재실행 사유';
COMMENT ON COLUMN tb_batch_run.trace_id IS '요청 추적 ID';
COMMENT ON COLUMN tb_batch_run.read_cnt IS '읽은 건수(실행기가 보고한 경우)';
COMMENT ON COLUMN tb_batch_run.write_cnt IS '저장 건수(실행기가 보고한 경우)';
COMMENT ON COLUMN tb_batch_run.skip_cnt IS '건너뛴 건수(실행기가 보고한 경우)';
COMMENT ON COLUMN tb_svc_request.svc_req_id IS '서비스 신청 ID(PK)';
COMMENT ON COLUMN tb_svc_request.requester_id IS '신청자 사용자 ID';
COMMENT ON COLUMN tb_svc_request.svc_type_code IS '서비스 유형(IT/GA/HR/ETC)';
COMMENT ON COLUMN tb_svc_request.title IS '신청 제목';
COMMENT ON COLUMN tb_svc_request.content IS '신청 내용(일반 텍스트)';
COMMENT ON COLUMN tb_svc_request.status_code IS '처리 상태(REQUESTED/IN_PROGRESS/COMPLETED/REJECTED/CANCELED)';
COMMENT ON COLUMN tb_svc_request.result_comment IS '처리 결과·반려 사유';
COMMENT ON COLUMN tb_svc_request.handled_by IS '처리자 로그인 ID';
COMMENT ON COLUMN tb_svc_request.handled_at IS '최종 처리 일시';
COMMENT ON COLUMN tb_svc_request.created_at IS '생성 일시';
COMMENT ON COLUMN tb_svc_request.created_by IS '생성자';
COMMENT ON COLUMN tb_svc_request.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_svc_request.updated_by IS '변경자';
COMMENT ON COLUMN tb_user_favorite.favorite_id IS '즐겨찾기 ID(PK)';
COMMENT ON COLUMN tb_user_favorite.user_id IS '사용자 ID';
COMMENT ON COLUMN tb_user_favorite.menu_id IS '즐겨찾기 메뉴 ID';
COMMENT ON COLUMN tb_user_favorite.sort_ordr IS '표시 순서';
COMMENT ON COLUMN tb_user_favorite.created_at IS '생성 일시';
COMMENT ON COLUMN tb_user_favorite.created_by IS '생성자';
COMMENT ON COLUMN tb_user_favorite.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_user_favorite.updated_by IS '변경자';
COMMENT ON COLUMN tb_user_ntcn_setting.user_id IS '사용자 ID';
COMMENT ON COLUMN tb_user_ntcn_setting.category_code IS '알림 분류(APPROVAL/LEAVE/SERVICE/NOTICE/BOARD)';
COMMENT ON COLUMN tb_user_ntcn_setting.use_yn IS '수신 여부(Y/N). 행이 없으면 수신(Y)으로 본다';
COMMENT ON COLUMN tb_user_ntcn_setting.created_at IS '생성 일시';
COMMENT ON COLUMN tb_user_ntcn_setting.created_by IS '생성자';
COMMENT ON COLUMN tb_user_ntcn_setting.updated_at IS '변경 일시';
COMMENT ON COLUMN tb_user_ntcn_setting.updated_by IS '변경자';
COMMENT ON COLUMN tb_user_ntcn_setting.web_yn IS '웹 알림 수신동의';
COMMENT ON COLUMN tb_user_ntcn_setting.mail_yn IS '메일 수신동의';
COMMENT ON COLUMN tb_user_ntcn_setting.sms_yn IS 'SMS 수신동의';
COMMENT ON COLUMN tb_user_ntcn_setting.talk_yn IS '알림톡 수신 여부(Y/N)';
COMMENT ON COLUMN tb_inquiry.inquiry_id IS '문의 ID(PK)';
COMMENT ON COLUMN tb_inquiry.requester_id IS '작성자 사용자 ID';
COMMENT ON COLUMN tb_inquiry.type_code IS '유형(QUESTION/ERROR/IMPROVEMENT)';
COMMENT ON COLUMN tb_inquiry.title IS '문의 제목(일반 텍스트)';
COMMENT ON COLUMN tb_inquiry.body IS '문의 본문(일반 텍스트)';
COMMENT ON COLUMN tb_inquiry.related_screen_code IS '관련 WCP 메뉴 코드';
COMMENT ON COLUMN tb_inquiry.status_code IS '상태(RECEIVED/IN_PROGRESS/ANSWERED/CLOSED/CANCELED)';
COMMENT ON COLUMN tb_inquiry.answer_body IS '공개 답변 본문';
COMMENT ON COLUMN tb_inquiry.answered_at IS '답변 일시';
COMMENT ON COLUMN tb_inquiry.answered_by IS '답변자 로그인 ID';
COMMENT ON COLUMN tb_inquiry.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_inquiry.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_inquiry.updated_at IS '변경 일시 및 낙관적 잠금 버전';
COMMENT ON COLUMN tb_inquiry.updated_by IS '최종 변경자 ID';
COMMENT ON COLUMN tb_auth_request.auth_request_id IS '계정 요청 ID(PK)';
COMMENT ON COLUMN tb_auth_request.request_type_code IS '요청 유형(SIGNUP/ID_RECOVERY/PASSWORD_RESET)';
COMMENT ON COLUMN tb_auth_request.applicant_name IS '신청자 성명';
COMMENT ON COLUMN tb_auth_request.login_id IS '희망 또는 확인 대상 로그인 ID';
COMMENT ON COLUMN tb_auth_request.dept_nm IS '신청자 소속';
COMMENT ON COLUMN tb_auth_request.email IS '회신용 이메일';
COMMENT ON COLUMN tb_auth_request.mobile_no IS '회신용 휴대전화번호';
COMMENT ON COLUMN tb_auth_request.message IS '가입 신청 사유';
COMMENT ON COLUMN tb_auth_request.status_code IS '처리 상태(REQUESTED/IN_PROGRESS/COMPLETED/REJECTED)';
COMMENT ON COLUMN tb_auth_request.admin_comment IS '관리자 처리 메모';
COMMENT ON COLUMN tb_auth_request.processed_at IS '완료 또는 반려 처리 일시';
COMMENT ON COLUMN tb_auth_request.processed_by IS '완료 또는 반려 처리자';
COMMENT ON COLUMN tb_auth_request.created_at IS '접수 일시';
COMMENT ON COLUMN tb_auth_request.created_by IS '접수자(로그인 전 요청은 NULL)';
COMMENT ON COLUMN tb_auth_request.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_auth_request.updated_by IS '최종 수정자(로그인 전 요청은 NULL)';
COMMENT ON COLUMN tb_if_system.system_code IS 'Source system code';
COMMENT ON COLUMN tb_if_system.system_name IS 'Source system name';
COMMENT ON COLUMN tb_if_system.sync_mode IS 'Configured execution mode';
COMMENT ON COLUMN tb_if_system.enabled_yn IS 'Enabled Y/N';
COMMENT ON COLUMN tb_if_system.retry_limit IS 'Maximum retry reservations';
COMMENT ON COLUMN tb_if_system.sort_order IS 'Display order';
COMMENT ON COLUMN tb_if_system.created_at IS 'Created time';
COMMENT ON COLUMN tb_if_system.created_by IS 'Creator';
COMMENT ON COLUMN tb_if_system.updated_at IS 'Updated time';
COMMENT ON COLUMN tb_if_system.updated_by IS 'Updater';
COMMENT ON COLUMN tb_if_run.run_id IS 'Run ID';
COMMENT ON COLUMN tb_if_run.system_code IS 'Source code';
COMMENT ON COLUMN tb_if_run.job_code IS 'Interface job code';
COMMENT ON COLUMN tb_if_run.job_name IS 'Job name';
COMMENT ON COLUMN tb_if_run.direction IS 'IN or OUT';
COMMENT ON COLUMN tb_if_run.transaction_id IS 'Source transaction ID';
COMMENT ON COLUMN tb_if_run.status_code IS 'SUCCESS/FAILED/PARTIAL/RETRY_REQUESTED/RUNNING/DELAYED';
COMMENT ON COLUMN tb_if_run.request_url IS 'Observed endpoint; never used as execution input';
COMMENT ON COLUMN tb_if_run.error_code IS 'Safe error code';
COMMENT ON COLUMN tb_if_run.trace_id IS 'Request trace ID';
COMMENT ON COLUMN tb_if_run.request_payload IS 'Access-controlled source request; response always masked';
COMMENT ON COLUMN tb_if_run.response_payload IS 'Access-controlled source response; response always masked';
COMMENT ON COLUMN tb_if_run.created_at IS 'Occurred time';
COMMENT ON COLUMN tb_if_run.created_by IS 'Recording actor';
COMMENT ON COLUMN tb_if_run.updated_at IS 'Updated time';
COMMENT ON COLUMN tb_if_run.updated_by IS 'Updater';
COMMENT ON COLUMN tb_if_record.record_id IS 'Record ID';
COMMENT ON COLUMN tb_if_record.run_id IS 'Parent run';
COMMENT ON COLUMN tb_if_record.business_key IS 'Server-only business key';
COMMENT ON COLUMN tb_if_record.status_code IS 'SUCCESS/FAILED/RETRY_REQUESTED/RUNNING';
COMMENT ON COLUMN tb_if_record.attempts IS 'Reserved retry attempts';
COMMENT ON COLUMN tb_if_record.created_at IS 'Created time';
COMMENT ON COLUMN tb_if_record.created_by IS 'Recorder';
COMMENT ON COLUMN tb_if_record.updated_at IS 'Updated time';
COMMENT ON COLUMN tb_if_record.updated_by IS 'Updater';
COMMENT ON COLUMN tb_if_request.request_id IS 'Caller idempotency UUID';
COMMENT ON COLUMN tb_if_request.request_spec IS 'Canonical non-payload request scope';
COMMENT ON COLUMN tb_if_request.accepted_count IS 'Queued record count';
COMMENT ON COLUMN tb_if_request.created_at IS 'Accepted time';
COMMENT ON COLUMN tb_if_request.created_by IS 'Authenticated operator';
COMMENT ON COLUMN tb_if_command.command_id IS 'Execution idempotency key';
COMMENT ON COLUMN tb_if_command.request_id IS 'Operator request ID';
COMMENT ON COLUMN tb_if_command.system_code IS 'Registered source';
COMMENT ON COLUMN tb_if_command.record_id IS 'Only this failed record may be replayed';
COMMENT ON COLUMN tb_if_command.command_type IS 'SYNC/RETRY';
COMMENT ON COLUMN tb_if_command.status_code IS 'REQUESTED/RUNNING/SUCCESS/FAILED';
COMMENT ON COLUMN tb_if_command.created_at IS 'Accepted time';
COMMENT ON COLUMN tb_if_command.created_by IS 'Operator';
COMMENT ON COLUMN tb_if_command.updated_at IS 'Updated time';
COMMENT ON COLUMN tb_if_command.updated_by IS 'Executor';
COMMENT ON COLUMN tb_aprv_form.aprv_form_id IS '결재 양식 ID(PK)';
COMMENT ON COLUMN tb_aprv_form.form_code IS '결재 양식 코드';
COMMENT ON COLUMN tb_aprv_form.form_nm IS '결재 양식명';
COMMENT ON COLUMN tb_aprv_form.aprv_type_code IS '결재 유형 코드(tb_aprv_doc.aprv_type_code 와 같은 값)';
COMMENT ON COLUMN tb_aprv_form.form_desc IS '양식 설명';
COMMENT ON COLUMN tb_aprv_form.form_tmpl IS '본문 양식(기본 서식)';
COMMENT ON COLUMN tb_aprv_form.sort_ordr IS '표시 순서';
COMMENT ON COLUMN tb_aprv_form.use_yn IS '사용 여부';
COMMENT ON COLUMN tb_aprv_form.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_aprv_form.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_aprv_form.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_aprv_form.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_aprv_form.default_line_json IS '양식별 기본 결재선 규칙(JSON)';
COMMENT ON COLUMN tb_aprv_form.biz_link_type IS '연계 업무 구분(LEAVE 휴가, SVC 서비스 신청 등)';
COMMENT ON COLUMN tb_aprv_form.keep_years IS '문서 보존 년한(년, NULL 이면 영구/기본 정책)';
COMMENT ON COLUMN tb_aprv_form.delegate_role IS '전결 가능 직책 코드(예: TEAM_LEAD)';
COMMENT ON COLUMN tb_meet_room.room_id IS '회의실 ID(PK)';
COMMENT ON COLUMN tb_meet_room.room_code IS '회의실 코드';
COMMENT ON COLUMN tb_meet_room.room_nm IS '회의실명';
COMMENT ON COLUMN tb_meet_room.location_desc IS '위치';
COMMENT ON COLUMN tb_meet_room.capacity IS '수용 인원';
COMMENT ON COLUMN tb_meet_room.room_meta_json IS '회의실 스펙 JSON(floor, capacity, equip[], openHm, closeHm)';
COMMENT ON COLUMN tb_meet_room.use_yn IS '사용 여부';
COMMENT ON COLUMN tb_meet_room.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_meet_room.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_meet_room.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_meet_room.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_meet_rsv.rsv_id IS '회의실 예약 ID(PK)';
COMMENT ON COLUMN tb_meet_rsv.room_id IS '회의실 ID(tb_meet_room)';
COMMENT ON COLUMN tb_meet_rsv.user_id IS '예약자 사용자 ID(tb_user)';
COMMENT ON COLUMN tb_meet_rsv.rsv_date IS '예약 일자';
COMMENT ON COLUMN tb_meet_rsv.start_hm IS '시작 시각(HHmm)';
COMMENT ON COLUMN tb_meet_rsv.end_hm IS '종료 시각(HHmm)';
COMMENT ON COLUMN tb_meet_rsv.dept_id IS '예약자 소속 부서 ID(tb_dept)';
COMMENT ON COLUMN tb_meet_rsv.title IS '회의 제목';
COMMENT ON COLUMN tb_meet_rsv.attendee_json IS '참석자 ID 배열 JSON';
COMMENT ON COLUMN tb_meet_rsv.memo_txt IS '비고·비품 요청사항';
COMMENT ON COLUMN tb_meet_rsv.status_code IS '예약 상태(RESERVED 예약확정, CANCELED 취소, NOSHOW 미입실)';
COMMENT ON COLUMN tb_meet_rsv.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_meet_rsv.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_meet_rsv.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_meet_rsv.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_survey_event_rsp.rsp_id IS '설문·행사 응답 ID(PK)';
COMMENT ON COLUMN tb_survey_event_rsp.post_id IS '대상 게시글 ID(tb_board_post, 설문·행사 게시판 글)';
COMMENT ON COLUMN tb_survey_event_rsp.user_id IS '응답자 사용자 ID(tb_user)';
COMMENT ON COLUMN tb_survey_event_rsp.rsp_type_code IS '응답 유형(SURVEY 설문, EVENT 행사 신청)';
COMMENT ON COLUMN tb_survey_event_rsp.rsp_cntnt IS '응답 내용';
COMMENT ON COLUMN tb_survey_event_rsp.status_code IS '상태(DRAFT 임시저장, SUBMITTED 제출, CANCELED 취소)';
COMMENT ON COLUMN tb_survey_event_rsp.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_survey_event_rsp.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_survey_event_rsp.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_survey_event_rsp.updated_by IS '최종 수정자 ID';
COMMENT ON COLUMN tb_dev_doc_table.doc_id IS '개발 문서 ID(tb_dev_doc)';
COMMENT ON COLUMN tb_dev_doc_table.tbl_nm IS '관련 테이블 물리명';
COMMENT ON COLUMN tb_dev_doc_table.sort_ordr IS '표시 순서';
COMMENT ON COLUMN tb_dev_doc_table.created_at IS '최초 생성 일시';
COMMENT ON COLUMN tb_dev_doc_table.created_by IS '최초 생성자 ID';
COMMENT ON COLUMN tb_dev_doc_table.updated_at IS '최종 변경 일시';
COMMENT ON COLUMN tb_dev_doc_table.updated_by IS '최종 수정자 ID';

-- ---------------------------------------------------------------------
-- 6. 식별자(IDENTITY) 시작 번호
--    예제 데이터(h2-data.sql)가 PK 를 직접 지정하므로, 이후 화면에서 등록하는 행이 예제 PK 와 겹치지 않도록 시작 번호를 올린다.
-- ---------------------------------------------------------------------
ALTER TABLE tb_dept ALTER COLUMN dept_id RESTART WITH 100;
ALTER TABLE tb_user ALTER COLUMN user_id RESTART WITH 1004;
ALTER TABLE tb_sys ALTER COLUMN sys_id RESTART WITH 10;
ALTER TABLE tb_sec_policy ALTER COLUMN policy_id RESTART WITH 100;
ALTER TABLE tb_author_grp ALTER COLUMN author_grp_id RESTART WITH 20;
ALTER TABLE tb_user_author ALTER COLUMN user_author_id RESTART WITH 100;
ALTER TABLE tb_menu ALTER COLUMN menu_id RESTART WITH 1000;
ALTER TABLE tb_author_menu ALTER COLUMN author_menu_id RESTART WITH 10000;
ALTER TABLE tb_prog ALTER COLUMN prog_id RESTART WITH 10000;
ALTER TABLE tb_cmmn_code_grp ALTER COLUMN code_grp_id RESTART WITH 1000;
ALTER TABLE tb_cmmn_code ALTER COLUMN cmmn_code_id RESTART WITH 30000;
ALTER TABLE tb_cmmn_msg ALTER COLUMN cmmn_msg_id RESTART WITH 10000;
ALTER TABLE tb_file_policy ALTER COLUMN file_policy_id RESTART WITH 30000;
ALTER TABLE tb_file ALTER COLUMN file_id RESTART WITH 40000;
ALTER TABLE tb_ntcn_tmpl ALTER COLUMN ntcn_tmpl_id RESTART WITH 50000;
ALTER TABLE tb_ntcn_his ALTER COLUMN ntcn_his_id RESTART WITH 10000;
ALTER TABLE tb_sys_log ALTER COLUMN log_seq RESTART WITH 1000000;
ALTER TABLE tb_user_group ALTER COLUMN user_group_id RESTART WITH 100;
ALTER TABLE tb_user_group_member ALTER COLUMN user_group_member_id RESTART WITH 1000;
ALTER TABLE tb_user_group_auth ALTER COLUMN user_group_auth_id RESTART WITH 1000;
ALTER TABLE tb_aprv_doc ALTER COLUMN aprv_doc_id RESTART WITH 60000;
ALTER TABLE tb_aprv_line ALTER COLUMN aprv_line_id RESTART WITH 100000;

-- EVENT PARTICIPATION 2026-12-21
-- =====================================================================
-- 파일명      : wcps-api/src/main/resources/db/local/h2_crt_schema.sql
-- 프로그램 목적: local(H2 인메모리, MODE=MariaDB) 최종 스키마. 기동 시 이 파일 하나로 모든 테이블을 만든다.
-- 생성 방법   : database/tools/generate_h2_schema.py 가 아래 두 파일을 해석해 생성한다 (직접 고치지 말고 원본을 고친 뒤 재생성).
--                 · database/migration/V001__create_tables.sql        (MariaDB 단일 원본 DDL)
--                 · database/seed/CHANGEDDL_2026-11.sql      (dev 정렬: UNIQUE KEY, updated_at DATETIME(3))
-- 변환 규칙   : COMMENT → COMMENT ON, AUTO_INCREMENT → IDENTITY, UNSIGNED·ENGINE·CHARSET 제거, 복합 ALTER → 절 단위 분해
-- 실행 순서   : ① 기존 테이블 삭제(재실행 대비) → ② 테이블 생성(PK·UNIQUE·CHECK 포함) → ③ 외래키 → ④ 인덱스
--               → ⑤ 설명(COMMENT ON) → ⑥ 식별자(IDENTITY) 시작 번호 보정. 이후 h2_crt_data.sql 이 적재된다.
-- 테이블 수   : 3
-- ---------------------------------------------------------------------
-- 변경이력
--   2026.11.15  WCPS  V001 전체 해석 방식으로 재작성 (기존: V001 + 보정 스크립트 2단계 → 단일 최종 스키마)
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 기존 테이블 삭제 (devtools 재시작 등으로 같은 메모리 DB 에 다시 실행해도 오류 없이 재생성)
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS tb_event_target CASCADE;
DROP TABLE IF EXISTS tb_event_application CASCADE;
DROP TABLE IF EXISTS tb_event CASCADE;

-- ---------------------------------------------------------------------
-- 2. 테이블 생성
-- ---------------------------------------------------------------------
CREATE TABLE tb_event (
    event_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    sys_id BIGINT NOT NULL,
    event_type_code VARCHAR(30) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT NULL,
    place VARCHAR(200) NOT NULL,
    starts_at DATETIME(3) NOT NULL,
    ends_at DATETIME(3) NOT NULL,
    apply_from DATETIME(3) NOT NULL,
    apply_to DATETIME(3) NOT NULL,
    cancel_to DATETIME(3) NULL,
    max_cnt INT NULL,
    applied_cnt INT NOT NULL DEFAULT 0,
    waitlist_yn CHAR(1) NOT NULL DEFAULT 'N',
    waitlist_max INT NULL,
    scope_type_code VARCHAR(20) NOT NULL DEFAULT 'COMPANY',
    owner_dept_id BIGINT NULL,
    manager_user_id BIGINT NULL,
    fee_amt INT NOT NULL DEFAULT 0,
    work_credit_yn CHAR(1) NOT NULL DEFAULT 'N',
    apply_form_json JSON NULL,
    file_grp_id BIGINT NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    version INT NOT NULL DEFAULT 1,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    KEY ix_tb_event_list (sys_id, status_code, apply_to, event_id),
    CONSTRAINT pk_tb_event PRIMARY KEY (event_id),
    CONSTRAINT ck_tb_event_dates CHECK (ends_at > starts_at AND apply_to >= apply_from AND apply_to <= starts_at),
    CONSTRAINT ck_tb_event_status CHECK (status_code IN ('DRAFT','PUBLISHED','CLOSED','CANCELED')),
    CONSTRAINT ck_tb_event_scope CHECK (scope_type_code IN ('COMPANY','DEPT')),
    CONSTRAINT ck_tb_event_yn CHECK (waitlist_yn IN ('Y','N') AND work_credit_yn IN ('Y','N'))
);

CREATE TABLE tb_event_application (
    application_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    event_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    status_code VARCHAR(20) NOT NULL,
    waitlist_no INT NULL,
    option_json JSON NULL,
    memo VARCHAR(200) NULL,
    add_calendar_yn CHAR(1) NOT NULL DEFAULT 'N',
    schedule_id BIGINT NULL,
    applied_at DATETIME(3) NOT NULL,
    canceled_at DATETIME(3) NULL,
    promoted_at DATETIME(3) NULL,
    cancel_reason_code VARCHAR(30) NULL,
    version INT NOT NULL DEFAULT 1,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NULL,
    KEY ix_tb_event_application_wait (event_id, status_code, applied_at, application_id),
    CONSTRAINT pk_tb_event_application PRIMARY KEY (application_id),
    CONSTRAINT uk_tb_event_application_user UNIQUE (event_id, user_id),
    CONSTRAINT ck_tb_event_application_status CHECK (status_code IN ('APPLIED','WAITING','CANCELED','ATTENDED','NO_SHOW')),
    CONSTRAINT ck_tb_event_application_calendar CHECK (add_calendar_yn IN ('Y','N'))
);

CREATE TABLE tb_event_target (
    event_id BIGINT NOT NULL,
    dept_id BIGINT NOT NULL,
    include_sub_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    KEY ix_tb_event_target_dept (dept_id, event_id),
    CONSTRAINT pk_tb_event_target PRIMARY KEY (event_id, dept_id),
    CONSTRAINT ck_tb_event_target_yn CHECK (include_sub_yn IN ('Y','N'))
);

-- ---------------------------------------------------------------------
-- 3. 외래키 (참조 테이블이 모두 만들어진 뒤 추가한다)
-- ---------------------------------------------------------------------
ALTER TABLE tb_event ADD CONSTRAINT fk_tb_event_sys FOREIGN KEY (sys_id) REFERENCES tb_sys (sys_id);
ALTER TABLE tb_event ADD CONSTRAINT fk_tb_event_owner_dept FOREIGN KEY (owner_dept_id) REFERENCES tb_dept (dept_id);
ALTER TABLE tb_event ADD CONSTRAINT fk_tb_event_manager FOREIGN KEY (manager_user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_event ADD CONSTRAINT fk_tb_event_file_grp FOREIGN KEY (file_grp_id) REFERENCES tb_file_grp (file_grp_id);
ALTER TABLE tb_event_application ADD CONSTRAINT fk_tb_event_application_event FOREIGN KEY (event_id) REFERENCES tb_event (event_id);
ALTER TABLE tb_event_application ADD CONSTRAINT fk_tb_event_application_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id);
ALTER TABLE tb_event_application ADD CONSTRAINT fk_tb_event_application_schedule FOREIGN KEY (schedule_id) REFERENCES tb_personal_schedule (schedule_id) ON DELETE SET NULL;
ALTER TABLE tb_event_target ADD CONSTRAINT fk_tb_event_target_event FOREIGN KEY (event_id) REFERENCES tb_event (event_id);
ALTER TABLE tb_event_target ADD CONSTRAINT fk_tb_event_target_dept FOREIGN KEY (dept_id) REFERENCES tb_dept (dept_id);

-- ---------------------------------------------------------------------
-- 4. 인덱스
-- ---------------------------------------------------------------------

-- ---------------------------------------------------------------------
-- 5. 테이블·컬럼 설명 (H2 COMMENT ON, IDE Database 도구에서 확인)
-- ---------------------------------------------------------------------
COMMENT ON COLUMN tb_event.event_id IS '행사 ID';
COMMENT ON COLUMN tb_event.sys_id IS '시스템 ID';
COMMENT ON COLUMN tb_event.event_type_code IS '행사 유형';
COMMENT ON COLUMN tb_event.title IS '행사명';
COMMENT ON COLUMN tb_event.description IS '행사 설명';
COMMENT ON COLUMN tb_event.place IS '장소';
COMMENT ON COLUMN tb_event.starts_at IS '시작 일시 UTC';
COMMENT ON COLUMN tb_event.ends_at IS '종료 일시 UTC';
COMMENT ON COLUMN tb_event.apply_from IS '신청 시작 UTC';
COMMENT ON COLUMN tb_event.apply_to IS '신청 마감 UTC';
COMMENT ON COLUMN tb_event.cancel_to IS '취소 마감 UTC';
COMMENT ON COLUMN tb_event.max_cnt IS '정원 NULL 무제한';
COMMENT ON COLUMN tb_event.applied_cnt IS '확정 인원';
COMMENT ON COLUMN tb_event.waitlist_yn IS '대기 허용';
COMMENT ON COLUMN tb_event.waitlist_max IS '대기 상한';
COMMENT ON COLUMN tb_event.scope_type_code IS '신청 대상';
COMMENT ON COLUMN tb_event.owner_dept_id IS '주관 부서';
COMMENT ON COLUMN tb_event.manager_user_id IS '담당자';
COMMENT ON COLUMN tb_event.fee_amt IS '참가비';
COMMENT ON COLUMN tb_event.work_credit_yn IS '근무 인정 표시';
COMMENT ON COLUMN tb_event.apply_form_json IS '신청 항목 정의';
COMMENT ON COLUMN tb_event.file_grp_id IS '첨부 그룹';
COMMENT ON COLUMN tb_event.status_code IS '행사 상태';
COMMENT ON COLUMN tb_event.version IS '변경 버전';
COMMENT ON COLUMN tb_event_application.application_id IS '신청 ID';
COMMENT ON COLUMN tb_event_application.event_id IS '행사 ID';
COMMENT ON COLUMN tb_event_application.user_id IS '신청 사용자';
COMMENT ON COLUMN tb_event_application.status_code IS '신청 상태';
COMMENT ON COLUMN tb_event_application.waitlist_no IS '접수 당시 대기 번호';
COMMENT ON COLUMN tb_event_application.option_json IS '신청 항목 답';
COMMENT ON COLUMN tb_event_application.memo IS '신청 메모';
COMMENT ON COLUMN tb_event_application.add_calendar_yn IS '내 일정 등록 선택';
COMMENT ON COLUMN tb_event_application.schedule_id IS '연동 개인 일정';
COMMENT ON COLUMN tb_event_application.applied_at IS '신청 일시 UTC';
COMMENT ON COLUMN tb_event_application.canceled_at IS '취소 일시 UTC';
COMMENT ON COLUMN tb_event_application.promoted_at IS '대기 확정 일시 UTC';
COMMENT ON COLUMN tb_event_application.cancel_reason_code IS '취소 사유';
COMMENT ON COLUMN tb_event_application.version IS '변경 버전';
COMMENT ON COLUMN tb_event_target.event_id IS '행사 ID';
COMMENT ON COLUMN tb_event_target.dept_id IS '대상 부서';
COMMENT ON COLUMN tb_event_target.include_sub_yn IS '하위 부서 포함';

-- ---------------------------------------------------------------------
-- 6. 식별자(IDENTITY) 시작 번호
--    예제 데이터(h2-data.sql)가 PK 를 직접 지정하므로, 이후 화면에서 등록하는 행이 예제 PK 와 겹치지 않도록 시작 번호를 올린다.
-- ---------------------------------------------------------------------

-- DRAFT SUBMISSION 2026-12-21
-- =====================================================================
-- 파일명      : wcps-api/src/main/resources/db/local/h2_crt_schema.sql
-- 프로그램 목적: local(H2 인메모리, MODE=MariaDB) 최종 스키마. 기동 시 이 파일 하나로 모든 테이블을 만든다.
-- 생성 방법   : database/tools/generate_h2_schema.py 가 아래 두 파일을 해석해 생성한다 (직접 고치지 말고 원본을 고친 뒤 재생성).
--                 · database/migration/V001__create_tables.sql        (MariaDB 단일 원본 DDL)
--                 · database/seed/CHANGEDDL_2026-11.sql      (dev 정렬: UNIQUE KEY, updated_at DATETIME(3))
-- 변환 규칙   : COMMENT → COMMENT ON, AUTO_INCREMENT → IDENTITY, UNSIGNED·ENGINE·CHARSET 제거, 복합 ALTER → 절 단위 분해
-- 실행 순서   : ① 기존 테이블 삭제(재실행 대비) → ② 테이블 생성(PK·UNIQUE·CHECK 포함) → ③ 외래키 → ④ 인덱스
--               → ⑤ 설명(COMMENT ON) → ⑥ 식별자(IDENTITY) 시작 번호 보정. 이후 h2_crt_data.sql 이 적재된다.
-- 테이블 수   : 1
-- ---------------------------------------------------------------------
-- 변경이력
--   2026.11.15  WCPS  V001 전체 해석 방식으로 재작성 (기존: V001 + 보정 스크립트 2단계 → 단일 최종 스키마)
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. 기존 테이블 삭제 (devtools 재시작 등으로 같은 메모리 DB 에 다시 실행해도 오류 없이 재생성)
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS tb_aprv_form_fav CASCADE;

-- ---------------------------------------------------------------------
-- 2. 테이블 생성
-- ---------------------------------------------------------------------
CREATE TABLE tb_aprv_form_fav (
    user_id BIGINT NOT NULL,
    form_id BIGINT NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    KEY ix_tb_aprv_form_fav_form (form_id),
    CONSTRAINT pk_tb_aprv_form_fav PRIMARY KEY (user_id, form_id)
);

-- ---------------------------------------------------------------------
-- 3. 외래키 (참조 테이블이 모두 만들어진 뒤 추가한다)
-- ---------------------------------------------------------------------
ALTER TABLE tb_aprv_form_fav ADD CONSTRAINT fk_tb_aprv_form_fav_user FOREIGN KEY (user_id) REFERENCES tb_user (user_id) ON DELETE CASCADE;
ALTER TABLE tb_aprv_form_fav ADD CONSTRAINT fk_tb_aprv_form_fav_form FOREIGN KEY (form_id) REFERENCES tb_aprv_form (aprv_form_id) ON DELETE CASCADE;

-- ---------------------------------------------------------------------
-- 4. 인덱스
-- ---------------------------------------------------------------------

-- ---------------------------------------------------------------------
-- 5. 테이블·컬럼 설명 (H2 COMMENT ON, IDE Database 도구에서 확인)
-- ---------------------------------------------------------------------
COMMENT ON COLUMN tb_aprv_form_fav.user_id IS '사용자 ID';
COMMENT ON COLUMN tb_aprv_form_fav.form_id IS '양식 ID';
COMMENT ON COLUMN tb_aprv_form_fav.created_at IS '등록 일시';

-- ---------------------------------------------------------------------
-- 6. 식별자(IDENTITY) 시작 번호
--    예제 데이터(h2-data.sql)가 PK 를 직접 지정하므로, 이후 화면에서 등록하는 행이 예제 PK 와 겹치지 않도록 시작 번호를 올린다.
-- ---------------------------------------------------------------------


-- CIM_BP_MGT 거래처 마스터, 담당자 및 결재 요청. MariaDB 10.6 이상.
-- 신규 테이블만 생성한다. 기존 환경은 적용 전에 tb_aprv_doc PK 타입과 충돌 여부를 확인한다.
CREATE TABLE tb_bp (
    bp_id BIGINT GENERATED BY DEFAULT AS IDENTITY COMMENT '거래처 ID',
    bp_code VARCHAR(20) NOT NULL COMMENT '서버 발급 거래처 코드',
    bp_nm VARCHAR(100) NOT NULL COMMENT '거래처명',
    bp_type_code VARCHAR(20) NOT NULL COMMENT '매출처, 매입처 또는 양쪽',
    nation_code CHAR(2) NOT NULL DEFAULT 'KR' COMMENT '국가 코드',
    biz_reg_no CHAR(10) NULL COMMENT '정규화된 사업자등록번호',
    ceo_nm VARCHAR(50) NOT NULL COMMENT '대표자명',
    biz_type_nm VARCHAR(100) NULL,
    biz_item_nm VARCHAR(100) NULL,
    zip_code VARCHAR(10) NULL,
    addr VARCHAR(200) NULL,
    addr_dtl VARCHAR(100) NULL,
    tel_no VARCHAR(20) NULL,
    stop_reason VARCHAR(200) NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_bp PRIMARY KEY (bp_id),
    CONSTRAINT uk_bp_code UNIQUE (bp_code),
    CONSTRAINT uk_bp_biz_reg_no UNIQUE (biz_reg_no),
    CONSTRAINT ck_bp_type CHECK (bp_type_code IN ('CUSTOMER','SUPPLIER','BOTH')),
    CONSTRAINT ck_bp_use CHECK (use_yn IN ('Y','N')),
    CONSTRAINT ck_bp_kr_number CHECK (nation_code <> 'KR' OR biz_reg_no IS NOT NULL)
);

CREATE INDEX ix_bp_name ON tb_bp (bp_nm, bp_id);
CREATE INDEX ix_bp_type_use ON tb_bp (bp_type_code, use_yn, bp_nm);

CREATE TABLE tb_bp_contact (
    contact_id BIGINT GENERATED BY DEFAULT AS IDENTITY COMMENT '담당자 ID',
    bp_id BIGINT NOT NULL COMMENT '거래처 ID',
    contact_nm VARCHAR(50) NOT NULL,
    dept_nm VARCHAR(100) NULL,
    tel_no VARCHAR(20) NULL,
    email VARCHAR(100) NULL,
    main_yn CHAR(1) NOT NULL DEFAULT 'N',
    use_yn CHAR(1) NOT NULL DEFAULT 'Y',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_bp_contact PRIMARY KEY (contact_id),
    CONSTRAINT fk_bp_contact_partner FOREIGN KEY (bp_id) REFERENCES tb_bp (bp_id),
    CONSTRAINT ck_bp_contact_main CHECK (main_yn IN ('Y','N')),
    CONSTRAINT ck_bp_contact_use CHECK (use_yn IN ('Y','N'))
);

CREATE INDEX ix_bp_contact_partner ON tb_bp_contact (bp_id, use_yn, contact_id);

CREATE TABLE tb_bp_req (
    req_id BIGINT GENERATED BY DEFAULT AS IDENTITY COMMENT '거래처 등록·변경 요청 ID',
    req_no VARCHAR(20) NOT NULL,
    req_type_code VARCHAR(20) NOT NULL,
    bp_id BIGINT NULL,
    biz_reg_no CHAR(10) NULL,
    req_json TEXT NOT NULL COMMENT '결재 요청 시점의 거래처 입력 스냅샷',
    req_reason VARCHAR(200) NOT NULL,
    status_code VARCHAR(20) NOT NULL DEFAULT 'REQUESTED',
    aprv_doc_id BIGINT NULL,
    applied_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NOT NULL,
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    updated_by VARCHAR(50) NOT NULL,
    CONSTRAINT pk_tb_bp_req PRIMARY KEY (req_id),
    CONSTRAINT uk_bp_req_no UNIQUE (req_no),
    CONSTRAINT uk_bp_req_approval UNIQUE (aprv_doc_id),
    CONSTRAINT fk_bp_req_partner FOREIGN KEY (bp_id) REFERENCES tb_bp (bp_id),
    CONSTRAINT fk_bp_req_approval FOREIGN KEY (aprv_doc_id) REFERENCES tb_aprv_doc (aprv_doc_id),
    CONSTRAINT ck_bp_req_type CHECK (req_type_code IN ('NEW','CHANGE')),
    CONSTRAINT ck_bp_req_status CHECK (status_code IN ('REQUESTED','APPROVED','REJECTED','CANCELED'))
);

CREATE INDEX ix_bp_req_biz_status ON tb_bp_req (biz_reg_no, status_code);
CREATE INDEX ix_bp_req_partner ON tb_bp_req (bp_id, status_code);

-- 개인 결재선과 대결 관리. MariaDB와 같은 UTC 시각으로 대결 기간을 판정한다.
CREATE TABLE IF NOT EXISTS tb_aprv_my_line (
 aprv_my_line_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
 user_id BIGINT NOT NULL,
 line_nm VARCHAR(50) NOT NULL,
 aprv_form_id BIGINT NULL,
 default_yn CHAR(1) NOT NULL DEFAULT 'N',
 sort_ordr INT NOT NULL DEFAULT 0,
 use_cnt INT NOT NULL DEFAULT 0,
 last_used_at TIMESTAMP(3) NULL,
 use_yn CHAR(1) NOT NULL DEFAULT 'Y',
 version BIGINT NOT NULL DEFAULT 0,
 line_nm_uk VARCHAR(50) GENERATED ALWAYS AS (CASE WHEN use_yn='Y' THEN line_nm END),
 created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by VARCHAR(50) NOT NULL,
 updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), updated_by VARCHAR(50) NOT NULL,
 PRIMARY KEY (aprv_my_line_id), UNIQUE KEY uk_tb_aprv_my_line_name (user_id,line_nm_uk), KEY ix_tb_aprv_my_line_owner(user_id,use_yn,sort_ordr),
 CONSTRAINT fk_tb_aprv_my_line_user FOREIGN KEY(user_id) REFERENCES tb_user(user_id),
 CONSTRAINT fk_tb_aprv_my_line_form FOREIGN KEY(aprv_form_id) REFERENCES tb_aprv_form(aprv_form_id),
 CONSTRAINT ck_tb_aprv_my_line_def CHECK(default_yn IN ('Y','N')), CONSTRAINT ck_tb_aprv_my_line_use CHECK(use_yn IN ('Y','N'))
);
CREATE TABLE IF NOT EXISTS tb_aprv_my_line_item (
 aprv_my_line_id BIGINT NOT NULL, item_seq SMALLINT NOT NULL, appr_type_code VARCHAR(30) NOT NULL,
 user_id BIGINT NOT NULL, created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by VARCHAR(50) NOT NULL,
 PRIMARY KEY(aprv_my_line_id,item_seq), UNIQUE KEY uk_tb_aprv_my_line_item_user(aprv_my_line_id,user_id),
 CONSTRAINT fk_tb_aprv_my_line_item_line FOREIGN KEY(aprv_my_line_id) REFERENCES tb_aprv_my_line(aprv_my_line_id) ON DELETE CASCADE,
 CONSTRAINT fk_tb_aprv_my_line_item_user FOREIGN KEY(user_id) REFERENCES tb_user(user_id),
 CONSTRAINT ck_tb_aprv_my_line_item_type CHECK(appr_type_code IN ('APPR','AGREE','CC'))
);
CREATE TABLE IF NOT EXISTS tb_aprv_proxy (
 aprv_proxy_id BIGINT GENERATED BY DEFAULT AS IDENTITY, user_id BIGINT NOT NULL, proxy_user_id BIGINT NOT NULL,
 start_at TIMESTAMP(3) NOT NULL, end_at TIMESTAMP(3) NOT NULL, reason VARCHAR(200) NULL, notify_yn CHAR(1) NOT NULL DEFAULT 'Y',
 status_code VARCHAR(30) NOT NULL DEFAULT 'ACTIVE', released_at TIMESTAMP(3) NULL, released_by VARCHAR(50) NULL,
 src_leave_req_id BIGINT NULL, version BIGINT NOT NULL DEFAULT 0,
 created_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by VARCHAR(50) NOT NULL,
 updated_at TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), updated_by VARCHAR(50) NOT NULL,
 PRIMARY KEY(aprv_proxy_id), KEY ix_tb_aprv_proxy_owner(user_id,status_code,start_at,end_at), KEY ix_tb_aprv_proxy_proxy(proxy_user_id,status_code,start_at,end_at),
 CONSTRAINT fk_tb_aprv_proxy_owner FOREIGN KEY(user_id) REFERENCES tb_user(user_id),
 CONSTRAINT fk_tb_aprv_proxy_proxy FOREIGN KEY(proxy_user_id) REFERENCES tb_user(user_id),
 CONSTRAINT fk_tb_aprv_proxy_leave FOREIGN KEY(src_leave_req_id) REFERENCES tb_leave_request(leave_req_id),
 CONSTRAINT ck_tb_aprv_proxy_self CHECK(proxy_user_id<>user_id), CONSTRAINT ck_tb_aprv_proxy_period CHECK(end_at>start_at),
 CONSTRAINT ck_tb_aprv_proxy_status CHECK(status_code IN ('ACTIVE','CANCELED','ENDED')), CONSTRAINT ck_tb_aprv_proxy_notify CHECK(notify_yn IN ('Y','N'))
);

CREATE ALIAS IF NOT EXISTS UTC_TIMESTAMP FOR "com.ruda.wcp.module.platform.approval.service.ProxyService.localDatabaseUtcTimestamp";

-- [변경 2026.12.30] 홈 오늘의 정보 : 원천(사용 여부·실패 횟수)
CREATE TABLE IF NOT EXISTS tb_info_source (
    info_code VARCHAR(30) NOT NULL,
    source_nm VARCHAR(100) NOT NULL,
    stale_min INT NOT NULL,
    use_yn CHAR(1) NOT NULL DEFAULT 'N',
    fail_cnt INT NOT NULL DEFAULT 0,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NULL,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_info_source PRIMARY KEY (info_code),
    CONSTRAINT ck_info_source_stale CHECK (stale_min > 0),
    CONSTRAINT ck_info_source_use CHECK (use_yn IN ('Y', 'N'))
);

-- [변경 2026.12.30] 홈 오늘의 정보 : 수집값(원천·지역·기준시각별 1건)
CREATE TABLE IF NOT EXISTS tb_info_snapshot (
    snapshot_id BIGINT GENERATED BY DEFAULT AS IDENTITY,
    info_code VARCHAR(30) NOT NULL,
    region_key VARCHAR(40) NOT NULL DEFAULT 'ALL',
    base_at DATETIME(3) NOT NULL,
    payload_json VARCHAR(1000000) NOT NULL,
    collected_at DATETIME(3) NOT NULL,
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    created_by VARCHAR(50) NULL,
    updated_at DATETIME(3) NULL,
    updated_by VARCHAR(50) NULL,
    CONSTRAINT pk_tb_info_snapshot PRIMARY KEY (snapshot_id),
    CONSTRAINT uk_info_snapshot UNIQUE (info_code, region_key, base_at),
    CONSTRAINT fk_info_snapshot_source FOREIGN KEY (info_code) REFERENCES tb_info_source (info_code)
);
CREATE INDEX IF NOT EXISTS ix_info_snapshot_base ON tb_info_snapshot (info_code, base_at);
