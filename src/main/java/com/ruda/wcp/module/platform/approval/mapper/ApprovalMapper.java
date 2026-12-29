package com.ruda.wcp.module.platform.approval.mapper;

import java.time.LocalDate;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.platform.approval.model.ApprovalDocument;
import com.ruda.wcp.module.platform.approval.model.ApprovalLine;
import com.ruda.wcp.module.platform.approval.model.PortalBoxQuery;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.platform.approval.mapper.ApprovalMapper
 * 프로그램 목적: 전자결재 SQL 연결 인터페이스 (SQL: resources/mapper/platform/approval/ApprovalMapper.xml)
 *  - 사용처    : ApprovalService, DraftSubmissionService, PortalApprovalDirectoryService.
 *  - 규칙      : 영향 행 수(int)를 돌려주는 update 는 0 이면 "다른 사용자가 먼저 처리함"으로 해석한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.20  WCPS    주석 표준화 (동작 변경 없음)
 * ============================================================================
 */
@Mapper
public interface ApprovalMapper {
    /** 대결 기간과 해당 문서의 중복 결재선 여부를 함께 확인한다. */
    boolean isActiveDeputy(@Param("docId") Long docId, @Param("ownerId") Long ownerId, @Param("actorId") Long actorId);
    List<Long> selectDefaultDepartmentHeads(@Param("userId") long userId, @Param("today") LocalDate today);
    List<Long> selectDepartmentHeadsForDraft(@Param("userId") long userId,
            @Param("deptId") Long deptId, @Param("today") LocalDate today);
    /** 결재자 후보(사용 중인 사용자, 본인 제외). 조인 결과라 CamelHashMap 로 받는다. */
    List<CamelHashMap> selectApprovers(@Param("excludeUserId") Long excludeUserId);
    long countPortalDirectory(@Param("excludeUserId") Long excludeUserId,
            @Param("keyword") String keyword, @Param("deptId") Long deptId);
    List<CamelHashMap> selectPortalDirectory(@Param("excludeUserId") Long excludeUserId,
            @Param("keyword") String keyword, @Param("deptId") Long deptId,
            @Param("size") Integer size, @Param("offset") long offset);
    long countRecentMyDone(@Param("userId") Long userId,
            @Param("fromAt") java.time.LocalDateTime fromAt,
            @Param("toExclusive") java.time.LocalDateTime toExclusive);
    /** 결재선 사용자 중 사용 중인 사람 수 (입력 수와 같아야 유효). */
    int countActiveUsers(@Param("userIds") List<Long> userIds);
    /** 결재 문서 등록 (생성된 PK 가 document 에 채워진다). */
    int insertDocument(ApprovalDocument document);
    /** 결재선 1행 등록. */
    int insertLine(ApprovalLine line);
    /** 문서 1건 조회. */
    Optional<ApprovalDocument> selectDocument(@Param("aprvDocId") Long aprvDocId);
    /** 문서의 결재선. */
    List<ApprovalLine> selectLines(@Param("aprvDocId") Long aprvDocId);
    /** 결재 대기함: 내가 현재 결재 순서인 진행 중 문서. */
    List<ApprovalDocument> selectWaitingDocuments(@Param("approverId") Long approverId);

    /**
     * 메소드명 : selectWaitingLineMeta
     * 하는 일  : 결재 대기 문서에서 본인 결재선의 구분(결재·합의)과 대결 여부를 조회한다.
     * @param approverId 로그인 사용자 PK
     * @return 목록(aprv_doc_id, appr_type_code, proxy_yn)
     * <pre>[사용처] ApprovalService.getWaiting</pre>
     */
    List<com.ruda.wcp.global.util.CamelHashMap> selectWaitingLineMeta(@Param("approverId") Long approverId);
    /** 내가 기안한 문서 (status·keyword 가 null 이면 조건 없음). */
    List<ApprovalDocument> selectMyDocuments(@Param("drafterId") Long drafterId,
            @Param("status") String status, @Param("keyword") String keyword);
    List<ApprovalDocument> selectPortalBoxDocuments(@Param("q") PortalBoxQuery query);
    long countPortalBoxDocuments(@Param("q") PortalBoxQuery query);
    int countApprovalExportPermission(@Param("userId") Long userId);
    List<com.ruda.wcp.global.util.CamelHashMap> selectMyExportDocuments(
            @Param("userId") Long userId, @Param("box") String box,
            @Param("ids") List<Long> ids, @Param("sort") String sort);
    /** 아직 결정하지 않은 첫 결재선(현재 순서). 모두 끝났으면 빈 값. */
    Optional<ApprovalLine> selectCurrentLine(@Param("aprvDocId") Long aprvDocId);

    int updateLineStatus(@Param("aprvLineId") Long aprvLineId, @Param("statCode") String statCode);
    /** 결재선 결정 기록. 이미 결정됐거나 본인 순서가 아니면 0. */
    int updateLineDecision(@Param("aprvLineId") Long aprvLineId, @Param("approverId") Long approverId,
            @Param("decision") String decision, @Param("comment") String comment);
    /** 처리 시점까지 유효한 대결인지 SQL에서 다시 확인한다. */
    int updateDeputyDecision(@Param("aprvLineId") Long aprvLineId, @Param("approverId") Long approverId,
            @Param("actorId") Long actorId,
            @Param("decision") String decision, @Param("comment") String comment);
    /** 문서 상태 전이. version 이 다르면 0 (낙관적 잠금). */
    int updateDocumentStatus(@Param("aprvDocId") Long aprvDocId, @Param("status") String status,
            @Param("version") Long version, @Param("updatedBy") String updatedBy);
    /** 활성 결재 양식 목록. */
    List<CamelHashMap> selectForms();

    /** 활성 결재 양식 1건(코드). */
    Optional<CamelHashMap> selectForm(@Param("formCode") String formCode);

    /** 결재자의 직책 코드(전결 가능 직책 비교용). */
    Optional<String> selectDutyCode(@Param("userId") Long userId);

    /** 임시저장 문서 수정(+상신 전환). DRAFT·기안자·version 이 모두 맞을 때만 1. */
    int updateDraftDocument(ApprovalDocument document);

    /** 임시저장 문서의 결재선 전체 삭제(수정 시 다시 저장). */
    int deleteLines(@Param("aprvDocId") Long aprvDocId);

    /** 남은 미처리 결재 단계(참조 제외)를 전결 생략(SKIP)으로 바꾼다. */
    int skipRemainingLines(@Param("aprvDocId") Long aprvDocId);

    /** 원천 업무 식별자 연결. */
    int updateResourceId(@Param("aprvDocId") Long aprvDocId, @Param("resourceId") String resourceId);

    /** 기안자 회수. 결재가 시작됐거나 version 이 다르면 0. */
    int withdrawDocument(@Param("aprvDocId") Long aprvDocId, @Param("drafterId") Long drafterId,
            @Param("version") Long version, @Param("updatedBy") String updatedBy);
    /** 본인 임시저장만 버전 조건으로 삭제한다. 결재선은 FK CASCADE로 함께 삭제된다. */
    int deleteDraftDocument(@Param("aprvDocId") Long aprvDocId, @Param("drafterId") Long drafterId,
            @Param("version") Long version);
    /** 화면의 양식 ID를 기존 결재 엔진의 formCode로 변환한다. */
    Optional<CamelHashMap> selectFormById(@Param("formId") Long formId);
    List<CamelHashMap> selectPortalForms(@Param("userId") Long userId);
    List<Long> selectRecentFormIds(@Param("userId") Long userId);
    int countFormFavorites(@Param("userId") Long userId);
    Long lockFavoriteOwner(@Param("userId") Long userId);
    int insertFormFavorite(@Param("userId") Long userId, @Param("formId") Long formId);
    int deleteFormFavorite(@Param("userId") Long userId, @Param("formId") Long formId);
    int countUserDepartment(@Param("userId") Long userId, @Param("deptId") Long deptId,
            @Param("today") LocalDate today);
    int countOwnedFileGroup(@Param("fileGrpId") Long fileGrpId, @Param("loginId") String loginId);
    int countGroupFiles(@Param("fileGrpId") Long fileGrpId, @Param("fileIds") List<Long> fileIds,
            @Param("requireClean") boolean requireClean);
    int countUnsafeGroupFiles(@Param("fileGrpId") Long fileGrpId);
}
