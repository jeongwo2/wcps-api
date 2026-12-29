-- 개인 결재선·대결 관리 테이블
CREATE TABLE tb_aprv_my_line (
 aprv_my_line_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
 user_id BIGINT UNSIGNED NOT NULL,
 line_nm VARCHAR(50) NOT NULL,
 aprv_form_id BIGINT UNSIGNED NULL,
 default_yn CHAR(1) NOT NULL DEFAULT 'N',
 sort_ordr INT NOT NULL DEFAULT 0,
 use_cnt INT UNSIGNED NOT NULL DEFAULT 0,
 last_used_at DATETIME(3) NULL,
 use_yn CHAR(1) NOT NULL DEFAULT 'Y',
 version BIGINT NOT NULL DEFAULT 0,
 line_nm_uk VARCHAR(50) AS (CASE WHEN use_yn='Y' THEN line_nm END) PERSISTENT,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by VARCHAR(50) NOT NULL,
 updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), updated_by VARCHAR(50) NOT NULL,
 PRIMARY KEY (aprv_my_line_id), UNIQUE KEY uk_tb_aprv_my_line_name (user_id,line_nm_uk), KEY ix_tb_aprv_my_line_owner(user_id,use_yn,sort_ordr),
 CONSTRAINT fk_tb_aprv_my_line_user FOREIGN KEY(user_id) REFERENCES tb_user(user_id),
 CONSTRAINT fk_tb_aprv_my_line_form FOREIGN KEY(aprv_form_id) REFERENCES tb_aprv_form(aprv_form_id),
 CONSTRAINT ck_tb_aprv_my_line_def CHECK(default_yn IN ('Y','N')), CONSTRAINT ck_tb_aprv_my_line_use CHECK(use_yn IN ('Y','N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE tb_aprv_my_line_item (
 aprv_my_line_id BIGINT UNSIGNED NOT NULL, item_seq SMALLINT UNSIGNED NOT NULL, appr_type_code VARCHAR(30) NOT NULL,
 user_id BIGINT UNSIGNED NOT NULL, created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by VARCHAR(50) NOT NULL,
 PRIMARY KEY(aprv_my_line_id,item_seq), UNIQUE KEY uk_tb_aprv_my_line_item_user(aprv_my_line_id,user_id),
 CONSTRAINT fk_tb_aprv_my_line_item_line FOREIGN KEY(aprv_my_line_id) REFERENCES tb_aprv_my_line(aprv_my_line_id) ON DELETE CASCADE,
 CONSTRAINT fk_tb_aprv_my_line_item_user FOREIGN KEY(user_id) REFERENCES tb_user(user_id),
 CONSTRAINT ck_tb_aprv_my_line_item_type CHECK(appr_type_code IN ('APPR','AGREE','CC'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
CREATE TABLE tb_aprv_proxy (
 aprv_proxy_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT, user_id BIGINT UNSIGNED NOT NULL, proxy_user_id BIGINT UNSIGNED NOT NULL,
 start_at DATETIME(3) NOT NULL, end_at DATETIME(3) NOT NULL, reason VARCHAR(200) NULL, notify_yn CHAR(1) NOT NULL DEFAULT 'Y',
 status_code VARCHAR(30) NOT NULL DEFAULT 'ACTIVE', released_at DATETIME(3) NULL, released_by VARCHAR(50) NULL,
 src_leave_req_id BIGINT UNSIGNED NULL, version BIGINT NOT NULL DEFAULT 0,
 created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3), created_by VARCHAR(50) NOT NULL,
 updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3), updated_by VARCHAR(50) NOT NULL,
 PRIMARY KEY(aprv_proxy_id), KEY ix_tb_aprv_proxy_owner(user_id,status_code,start_at,end_at), KEY ix_tb_aprv_proxy_proxy(proxy_user_id,status_code,start_at,end_at),
 CONSTRAINT fk_tb_aprv_proxy_owner FOREIGN KEY(user_id) REFERENCES tb_user(user_id),
 CONSTRAINT fk_tb_aprv_proxy_proxy FOREIGN KEY(proxy_user_id) REFERENCES tb_user(user_id),
 CONSTRAINT fk_tb_aprv_proxy_leave FOREIGN KEY(src_leave_req_id) REFERENCES tb_leave_request(leave_req_id),
 CONSTRAINT ck_tb_aprv_proxy_self CHECK(proxy_user_id<>user_id), CONSTRAINT ck_tb_aprv_proxy_period CHECK(end_at>start_at),
 CONSTRAINT ck_tb_aprv_proxy_status CHECK(status_code IN ('ACTIVE','CANCELED','ENDED')), CONSTRAINT ck_tb_aprv_proxy_notify CHECK(notify_yn IN ('Y','N'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
