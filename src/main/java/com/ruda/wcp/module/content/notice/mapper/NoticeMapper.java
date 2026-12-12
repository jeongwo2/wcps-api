package com.ruda.wcp.module.content.notice.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.content.notice.dto.request.NoticeSearchRequest;
import com.ruda.wcp.module.content.notice.model.Notice;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notice.mapper.NoticeMapper
 * 프로그램 목적: 공지 SQL 연결 (SQL: resources/mapper/content/notice/NoticeMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface NoticeMapper {

    /**
     * 메소드명 : selectNoticeList
     * 하는 일  : Notice 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] NoticeService 에서 호출
     * </pre>
     */
    List<Notice> selectNoticeList(NoticeSearchRequest condition);

    /**
     * 메소드명 : countNoticeList
     * 하는 일  : Notice 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] NoticeService 에서 호출
     * </pre>
     */
    long countNoticeList(NoticeSearchRequest condition);

    /**
     * 메소드명 : selectNotice
     * 하는 일  : Notice 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param noticeId SQL #{noticeId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] NoticeService 에서 호출
     * </pre>
     */
    Optional<Notice> selectNotice(@Param("noticeId") Long noticeId);

    /**
     * 메소드명 : insertNotice
     * 하는 일  : Notice 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param notice SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NoticeService 에서 호출
     * </pre>
     */
    int insertNotice(Notice notice);

    /**
     * 메소드명 : updateNotice
     * 하는 일  : Notice 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param notice SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NoticeService 에서 호출
     * </pre>
     */
    int updateNotice(Notice notice);

    /**
     * 메소드명 : updateNoticeStatus
     * 하는 일  : Notice Status 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param noticeId SQL #{noticeId} 에 바인딩되는 값
     * @param statusCode SQL #{statusCode} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NoticeService 에서 호출
     * </pre>
     */
    int updateNoticeStatus(@Param("noticeId") Long noticeId, @Param("statusCode") String statusCode, @Param("updatedBy") String updatedBy);

    /**
     * 메소드명 : deleteNotice
     * 하는 일  : Notice 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param noticeId SQL #{noticeId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NoticeService 에서 호출
     * </pre>
     */
    int deleteNotice(@Param("noticeId") Long noticeId);

    /** 게시 중인 공지의 조회수를 1 올린다. 영향 행 0 이면 없는 공지이거나 게시 중이 아니다. */
    int increaseNoticeViewCount(@Param("noticeId") Long noticeId);
}
