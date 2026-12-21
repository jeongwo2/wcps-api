package com.ruda.wcp.module.content.notice.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.request.PageCondition;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.notice.dto.NoticeAdminRequests;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.mapper.NoticeAdminMapper
 * 프로그램 목적: 공지사항 관리(CSM_NOTI_MGT) 데이터 접근. 목록·저장·상태 조치·고정·열람 현황 SQL 호출만 한다(업무 판단은 Service).
 * 주요 기능 : 1) 목록·요약·상세  2) 저장·조건부 UPDATE  3) 대상 부서·열람 집계
 * 코딩 순서 : ① 인터페이스 ② NoticeAdminMapper.xml 쿼리 ③ Service 호출
 * 연결 XML  : resources/mapper/content/notice/NoticeAdminMapper.xml
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface NoticeAdminMapper {

    /** 공지 목록(고정 우선) */
    List<CamelHashMap> selectNoticeList(@Param("c") NoticeAdminRequests.NoticeSearch c, @Param("now") LocalDateTime now,
            @Param("fromDt") LocalDateTime fromDt, @Param("toExcl") LocalDateTime toExcl);

    /** 공지 목록 건수 */
    int countNoticeList(@Param("c") NoticeAdminRequests.NoticeSearch c, @Param("now") LocalDateTime now,
            @Param("fromDt") LocalDateTime fromDt, @Param("toExcl") LocalDateTime toExcl);

    /** 엑셀용 공지 목록(limit 건) */
    List<CamelHashMap> selectNoticeExport(@Param("c") NoticeAdminRequests.NoticeSearch c, @Param("now") LocalDateTime now,
            @Param("fromDt") LocalDateTime fromDt, @Param("toExcl") LocalDateTime toExcl, @Param("limit") int limit);

    /** 상태 칩 건수(상태 조건 제외) */
    Optional<CamelHashMap> selectNoticeSummary(@Param("c") NoticeAdminRequests.NoticeSearch c, @Param("now") LocalDateTime now,
            @Param("fromDt") LocalDateTime fromDt, @Param("toExcl") LocalDateTime toExcl);

    /** 공지 상세(게시부서명 포함) */
    Optional<CamelHashMap> selectNoticeDetail(@Param("noticeId") Long noticeId, @Param("now") LocalDateTime now);

    /** 조치 직전 행 잠금(FOR UPDATE) */
    Optional<CamelHashMap> selectNoticeForUpdate(@Param("noticeId") Long noticeId);

    /** 대상 부서 목록 */
    List<CamelHashMap> selectNoticeTargets(@Param("noticeId") Long noticeId);

    /** 첨부 목록(삭제 제외) */
    List<CamelHashMap> selectNoticeFiles(@Param("fileGrpId") Long fileGrpId);

    /** 공지 등록 - row 에 noticeId 가 채워진다 */
    int insertNotice(@Param("row") CamelHashMap row);

    /** 공지 수정 - version(updated_at) 불일치면 0건 */
    int updateNotice(@Param("noticeId") Long noticeId, @Param("row") CamelHashMap row, @Param("version") LocalDateTime version);

    /** 대상 부서 전체 삭제(교체 1단계) */
    int deleteNoticeTargets(@Param("noticeId") Long noticeId);

    /** 대상 부서 1건 등록(교체 2단계) */
    int insertNoticeTarget(@Param("noticeId") Long noticeId, @Param("deptId") Long deptId, @Param("includeSubYn") String includeSubYn,
            @Param("actor") String actor);

    /** 상태 전이(게시종료·숨김·삭제·복구) - version 불일치면 0건 */
    int updateNoticeStatus(@Param("noticeId") Long noticeId, @Param("status") String status, @Param("prevStatus") String prevStatus,
            @Param("reason") String reason, @Param("publishTo") LocalDateTime publishTo, @Param("clearPin") boolean clearPin,
            @Param("version") LocalDateTime version, @Param("actor") String actor);

    /** 고정만 변경 - version 불일치면 0건 */
    int updateNoticePin(@Param("noticeId") Long noticeId, @Param("pinYn") String pinYn, @Param("pinOrdr") Integer pinOrdr,
            @Param("version") LocalDateTime version, @Param("actor") String actor);

    /** 고정 상한 직렬화용 시스템 행 잠금 */
    Long lockPlatform();

    /** 기간이 겹치는 고정 공지 수(자기 자신 제외) */
    int countOverlapPinned(@Param("selfId") Long selfId, @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** 첨부 그룹 존재 여부 */
    int existsFileGrp(@Param("fileGrpId") Long fileGrpId);

    /** 검사중·감염 첨부 수 */
    int countBlockedFiles(@Param("fileGrpId") Long fileGrpId);

    /** 사용 중인 부서 수(검증용) */
    int countActiveDepts(@Param("ids") List<Long> ids);

    /** 사용 중인 전체 부서의 (deptId, parentId) - 하위 부서 펼치기용 */
    List<CamelHashMap> selectDeptParents();

    /** 대상 인원 수(deptIds 가 null 이면 전사) */
    long countTargetUsers(@Param("deptIds") List<Long> deptIds);

    /** 열람 인원 수 */
    long countReadUsers(@Param("noticeId") Long noticeId, @Param("deptIds") List<Long> deptIds);

    /** 부서별 대상·열람 집계 */
    List<CamelHashMap> selectReadByDept(@Param("noticeId") Long noticeId, @Param("deptIds") List<Long> deptIds);

    /** 열람 명단(이름 마스킹은 Service) */
    List<CamelHashMap> selectReaders(@Param("noticeId") Long noticeId, @Param("deptIds") List<Long> deptIds, @Param("c") NoticeAdminRequests.ReadSearch c,
            @Param("limit") Integer limit);

    /** 열람 명단 건수 */
    int countReaders(@Param("noticeId") Long noticeId, @Param("deptIds") List<Long> deptIds, @Param("c") NoticeAdminRequests.ReadSearch c);

    /** 포털 상세 열람 기록(첫 열람 유지, 횟수 증가) */
    int upsertNoticeRead(@Param("noticeId") Long noticeId, @Param("loginId") String loginId);

    /** 변경 이력(최신순) */
    List<CamelHashMap> selectHistories(@Param("targetCode") String targetCode, @Param("refId") Long refId, @Param("c") PageCondition c);

    /** 변경 이력 건수 */
    int countHistories(@Param("targetCode") String targetCode, @Param("refId") Long refId);
}

/* ============================================================================
 * [코드 리뷰]
 * - 기능: 공지 관리 SQL 호출 창구. 업무 판단 없이 조회·행 잠금·조건부 UPDATE 만 한다.
 * - 데이터 흐름: Service → Mapper → tb_notice / tb_notice_target / tb_notice_read / tb_file / tb_user / tb_master_change_his
 * - 개선점: TODO:[개선안] 열람 집계가 커지면 게시 시점 대상 인원을 컬럼에 저장해 목록 성능을 높인다.
 * [초보자 핵심 개념]
 * 1) 조건부 UPDATE(낙관적 잠금): WHERE updated_at = 읽은 값 이 0건이면 누가 먼저 바꾼 것이다.
 * 2) 하위 부서 펼치기: 재귀 SQL 대신 부서 부모 관계를 읽어 자바에서 목록을 만들고 IN 으로 조회한다.
 * ============================================================================
 */
