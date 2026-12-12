/**
 * DOC_SHR_MGT - 내 문서·공유 문서함
 * <p>
 * 목적: 내 파일 저장·다운로드·내용 교체와 사용자별 공유 권한·만료일 관리.
 * <br>저장: tb_doc_document / tb_doc_share, 웹 루트 밖 UUID 파일명.
 * <br>보안: 소유자만 공유·삭제, 유효한 READ 공유는 다운로드, EDIT 공유는 내용 교체.
 * <br>API: /api/portal/documents. 인증·CSRF 및 리소스별 서버 검증을 적용한다.
 */
package com.ruda.wcp.module.document.shared;
