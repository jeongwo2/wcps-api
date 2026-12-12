package com.ruda.wcp.module.document.shared.mapper;

import java.time.LocalDate;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.module.document.shared.model.SharedDocument;
import com.ruda.wcp.module.document.shared.model.DocumentShare;
import com.ruda.wcp.module.document.shared.dto.DocumentUserResponse;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.document.shared.mapper.SharedDocumentMapper
 * 프로그램 목적: 내 문서·공유 SQL 연결 인터페이스 (SQL: resources/mapper/document/shared/SharedDocumentMapper.xml)
 *  - 대상 테이블: tb_doc_document, tb_doc_share
 *  - 사용처    : SharedDocumentService 만 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface SharedDocumentMapper {
    /** 로그인 ID → 사용자 PK. */
    Long findUser(@Param("loginId") String loginId);
    /** 공유 대상 후보 (소유자 제외). */
    List<DocumentUserResponse> users(@Param("ownerId") Long ownerId);
    /** 소유한 문서 목록. */
    List<SharedDocument> mine(@Param("ownerId") Long ownerId);
    /** 공유받은 문서 목록 (만료일이 today 이후인 공유만). */
    List<SharedDocument> shared(@Param("userId") Long userId, @Param("today") LocalDate today);
    /** 문서 1건 조회. */
    SharedDocument find(@Param("id") Long id);
    /** 문서 1건을 행 잠금(FOR UPDATE)으로 조회. 공유·삭제·교체 경합 방지용. */
    SharedDocument lock(@Param("id") Long id);
    /** 문서의 공유 목록. */
    List<DocumentShare> shares(@Param("id") Long id);
    /** 사용자의 유효한(만료 전) 공유 권한. 없으면 null. */
    DocumentShare grant(@Param("id") Long id, @Param("userId") Long userId, @Param("today") LocalDate today);
    /** 문서 등록 (생성된 PK 가 doc.id 에 채워진다). */
    void insert(SharedDocument doc);
    /** 소유자 본인 문서 삭제. 영향 행 수 반환. */
    int delete(@Param("id") Long id, @Param("ownerId") Long ownerId);
    /** 특정 사용자의 공유 삭제. */
    int deleteShare(@Param("id") Long id, @Param("userId") Long userId);
    /** 공유 등록. */
    void insertShare(@Param("id") Long id, @Param("userId") Long userId,
            @Param("permission") String permission, @Param("expires") LocalDate expires, @Param("actor") String actor);
    /** 파일 저장 키·크기·MIME 교체. */
    int updateContent(@Param("id") Long id, @Param("storageKey") String storageKey,
            @Param("size") long size, @Param("mimeType") String mimeType, @Param("actor") String actor);
}

