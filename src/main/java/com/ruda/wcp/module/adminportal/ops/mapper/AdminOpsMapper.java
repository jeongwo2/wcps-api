package com.ruda.wcp.module.adminportal.ops.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.adminportal.ops.dto.OpsDtos;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.adminportal.ops.mapper.AdminOpsMapper
 * 프로그램 목적: 관리자 포털 운영 기능 SQL 연결 — Q&A 답변, 첨부파일 관리, 배치 실행 이력·재처리
 *               (SQL: resources/mapper/adminportal/ops/AdminOpsMapper.xml)
 *  - 사용처    : InquiryAdminService, FileAdminService, BatchRunService 가 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface AdminOpsMapper {

    // ---- Q&A 답변 ----
    long countInquiries(@Param("c") OpsDtos.InquirySearch condition);

    /**
     * 메소드명 : selectInquiries
     * 하는 일  : Inquiries 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] InquiryAdminService, InquiryService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectInquiries(@Param("c") OpsDtos.InquirySearch condition);

    /** 문의 상세. 없으면 null. */
    CamelHashMap selectInquiry(@Param("inquiryId") Long inquiryId);

    /** 문의 상태를 행 잠금으로 조회한다. 없으면 null. */
    String lockInquiryStatus(@Param("inquiryId") Long inquiryId);

    /** 접수(RECEIVED) 문의를 처리 중으로 바꾼다. 다른 상태면 0. */
    int startInquiry(@Param("inquiryId") Long inquiryId, @Param("loginId") String loginId);

    /** 답변을 등록·수정하고 답변 완료로 만든다. 취소된 문의면 0. */
    int answerInquiry(@Param("inquiryId") Long inquiryId, @Param("answer") String answer, @Param("loginId") String loginId);

    // ---- 첨부파일 ----
    long countFiles(@Param("c") OpsDtos.FileSearch condition);

    /**
     * 메소드명 : selectFiles
     * 하는 일  : Files 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] FileAdminService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectFiles(@Param("c") OpsDtos.FileSearch condition);

    /** 파일 존재 여부(0 이면 없음). */
    CamelHashMap selectFile(@Param("fileId") Long fileId);

    int countFileById(@Param("fileId") Long fileId);

    /** 파일 논리 삭제. 이미 삭제됐으면 0. */
    int markFileDeleted(@Param("fileId") Long fileId, @Param("loginId") String loginId);

    /** 저장 현황 합계. 키: activeCount, deletedCount, activeBytes. */
    CamelHashMap selectFileTotals();

    /** 대상 유형별 사용 중 파일 수·용량. */
    List<CamelHashMap> selectFileUsageByRefType();

    /** 확장자별 사용 중 파일 수·용량(상위 10). */
    List<CamelHashMap> selectFileUsageByExtension();

    // ---- 배치 실행 이력 ----
    long countRuns(@Param("c") OpsDtos.RunSearch condition);

    /**
     * 메소드명 : selectRuns
     * 하는 일  : Runs 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] BatchRunService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectRuns(@Param("c") OpsDtos.RunSearch condition);

    /** 실행 이력 1건을 행 잠금으로 조회. 없으면 null. */
    CamelHashMap lockRun(@Param("runId") Long runId);

    /** 이 실행 이력에 대해 이미 요청된 재처리 건수. */
    int countRetryRequests(@Param("runId") Long runId);

    /** 재처리 요청 이력 등록. 키: jobId, retryOfRunId, loginId. */
    int insertRetryRun(CamelHashMap values);

    /** 배치 작업의 실행 요청 시각을 기록한다(배치 실행기가 처리). 사용 중이 아니면 0. */
    int requestJobRun(@Param("jobId") Long jobId, @Param("loginId") String loginId);
}
