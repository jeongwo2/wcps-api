package com.ruda.wcp.module.devportal.standard.mapper;

import java.time.LocalDate;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardSearchRequest;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardRequestSearch;
import com.ruda.wcp.module.devportal.standard.dto.request.StandardReviewQuery;


/* ============================================================================
 * 파일명: com.ruda.wcp.module.devportal.standard.mapper.StandardMapper
 * 프로그램 목적: 데이터 표준(용어·단어·도메인·코드) 조회와 표준 신청·검토 SQL 연결
 *               (SQL: resources/mapper/devportal/standard/StandardMapper.xml)
 *  - 결과      : 조인 결과는 CamelHashMap(키 camelCase)으로 받고 Service 에서 응답 DTO 로 변환한다.
 *  - 입력      : INSERT·UPDATE 값은 CamelHashMap 1개(키 camelCase, XML 에서 #{키})로 넘긴다.
 *  - 사용처    : StandardService 만 호출한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.12.28  검토 탭 서버 페이징·상세·요약 쿼리 연결
 * 2026.11.20  WCPS    최초작성
 * ============================================================================
 */
@Mapper // MyBatis Mapper 인터페이스 등록
public interface StandardMapper {
    /** 검토 목록과 전체 건수는 같은 담당 범위와 검색 조건을 사용한다. */
    long countReviewPage(@Param("c") StandardReviewQuery query, @Param("userId") Long reviewerId,
            @Param("admin") boolean admin, @Param("today") LocalDate today, @Param("tomorrow") LocalDate tomorrow);

    List<CamelHashMap> selectReviewPage(@Param("c") StandardReviewQuery query, @Param("userId") Long reviewerId,
            @Param("admin") boolean admin, @Param("today") LocalDate today, @Param("tomorrow") LocalDate tomorrow);

    /** 상세와 요약에도 목록과 동일한 검토 가시 범위를 적용한다. */
    CamelHashMap selectReviewDetail(@Param("id") Long id, @Param("userId") Long reviewerId, @Param("admin") boolean admin);

    CamelHashMap selectReviewSummary(@Param("userId") Long reviewerId, @Param("admin") boolean admin,
            @Param("today") LocalDate today, @Param("tomorrow") LocalDate tomorrow);

    List<CamelHashMap> selectWordsByNames(@Param("names") List<String> names);

    long countOwnedRequests(@Param("requesterId") Long requesterId, @Param("c") StandardRequestSearch query);

    List<CamelHashMap> selectOwnedRequests(@Param("requesterId") Long requesterId, @Param("c") StandardRequestSearch query);

    List<CamelHashMap> countOwnedByStatus(@Param("requesterId") Long requesterId);

    CamelHashMap selectDomain(@Param("id") Long id);

    List<CamelHashMap> selectCodeGroup(@Param("group") String group);


    // ---- 표준 조회 ----
    long countTerms(@Param("c") StandardSearchRequest condition);

    /** 용어 목록(도메인 정보 포함). */
    List<CamelHashMap> selectTerms(@Param("c") StandardSearchRequest condition);

    /** 용어 1건(도메인 정보 포함). 없으면 null. */
    CamelHashMap selectTerm(@Param("termId") Long termId);

    /** 용어를 구성하는 단어를 조합 순서대로 조회한다. */
    List<CamelHashMap> selectTermWords(@Param("termId") Long termId);

    /**
     * 메소드명 : countWords
     * 하는 일  : Words 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] StandardService 에서 호출
     * </pre>
     */
    long countWords(@Param("c") StandardSearchRequest condition);

    /**
     * 메소드명 : selectWords
     * 하는 일  : Words 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] StandardService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectWords(@Param("c") StandardSearchRequest condition);

    /**
     * 메소드명 : countDomains
     * 하는 일  : Domains 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] StandardService 에서 호출
     * </pre>
     */
    long countDomains(@Param("c") StandardSearchRequest condition);

    /**
     * 메소드명 : selectDomains
     * 하는 일  : Domains 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] StandardService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectDomains(@Param("c") StandardSearchRequest condition);

    /**
     * 메소드명 : countCodes
     * 하는 일  : Codes 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] StandardService 에서 호출
     * </pre>
     */
    long countCodes(@Param("c") StandardSearchRequest condition);

    /** 공통코드(그룹·상세) 목록 — 코드 표준 조회용. */
    List<CamelHashMap> selectCodes(@Param("c") StandardSearchRequest condition);

    // ---- 신청·검토 ----
    /** 사용 중인 도메인 존재 여부(0 이면 없음). */
    int countDomainById(@Param("domainId") Long domainId);

    /** 같은 이름(·컬럼명)의 등록된 표준 건수. reqType 은 TERM 또는 DOMAIN, eng 는 없으면 빈 문자열. */
    int countStandardByName(@Param("reqType") String reqType, @Param("name") String name, @Param("eng") String eng);

    /** 같은 이름(·컬럼명)의 진행 중(REQUESTED·SUPPLEMENT) 신청 건수. excludeReqId 는 없으면 0. */
    int countOpenRequests(@Param("reqType") String reqType, @Param("name") String name, @Param("eng") String eng,
            @Param("excludeReqId") long excludeReqId);

    /** 신청 등록. 생성된 PK 가 값 맵의 reqId 키에 채워진다. */
    int insertRequest(CamelHashMap values);

    /** 내 신청 목록(상태 필터 선택, 최근순). */
    List<CamelHashMap> selectMyRequests(@Param("requesterId") Long requesterId, @Param("status") String status);

    /** 검토 대상 목록(지정 상태, 오래된 순). 신청자 이름 포함. 최고관리자가 아니면 내게 지정됐거나 미지정인 신청만. */
    List<CamelHashMap> selectReviewList(@Param("status") String status, @Param("userId") Long userId, @Param("admin") boolean admin);

    /** 담당자 지정·해제(assigneeId null). 처리 전(REQUESTED)이 아니면 0. */
    int updateAssignee(@Param("reqId") Long reqId, @Param("assigneeId") Long assigneeId, @Param("loginId") String loginId);

    /** 사용자 PK 로 로그인 ID 조회(사용 중인 계정만). 없으면 null. */
    String selectLoginId(@Param("userId") Long userId);

    /** 신청 1건을 행 잠금(FOR UPDATE)으로 조회. 없으면 null. */
    CamelHashMap lockRequest(@Param("reqId") Long reqId);

    /** 보완·반려된 본인 신청을 수정해 다시 신청(상태 REQUESTED). 영향 행이 0 이면 수정 불가 상태. */
    int resubmitRequest(CamelHashMap values);

    /** 검토 결과 기록. 처리 전(REQUESTED)이 아니면 0. */
    int reviewRequest(CamelHashMap values);

    /** 승인된 표준 용어 등록. 생성된 PK 가 값 맵의 termId 키에 채워진다. */
    int insertTerm(CamelHashMap values);

    /** 승인된 표준 도메인 등록. 생성된 PK 가 값 맵의 domainId 키에 채워진다. */
    int insertDomain(CamelHashMap values);
}
