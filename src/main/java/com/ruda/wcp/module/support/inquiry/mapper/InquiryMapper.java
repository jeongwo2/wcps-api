package com.ruda.wcp.module.support.inquiry.mapper;

import java.time.LocalDateTime;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.module.support.inquiry.dto.request.InquirySearchRequest;
import com.ruda.wcp.module.support.inquiry.model.Inquiry;
import com.ruda.wcp.global.util.CamelHashMap;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.support.inquiry.mapper.InquiryMapper
 * 프로그램 목적: 문의 소유권·CMN_HELP 기능 권한과 영속성을 SQL로 확인한다.
 * 주요 기능: 본인 조회·등록·조건부 수정·취소 / 코딩 순서: Service → XML → DB
 * 변경이력: 2026.11.19 WCPS 최초작성
 * ============================================================================
 */
@Mapper // XML 매핑 등록
public interface InquiryMapper {
    enum Action { READ, CREATE, UPDATE }

    CamelHashMap selectOwnedSummary(@Param("requesterId") Long requesterId);

    /**
     * 메소드명 : selectAuthorizedRequester
     * 하는 일  : Authorized Requester 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param loginId SQL #{loginId} 에 바인딩되는 값
     * @param action SQL #{action} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] InquiryService 에서 호출
     * </pre>
     */
    Long selectAuthorizedRequester(@Param("loginId") String loginId, @Param("action") Action action);

    /**
     * 메소드명 : countRelatedScreen
     * 하는 일  : Related Screen 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param screenCode SQL #{screenCode} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] InquiryService 에서 호출
     * </pre>
     */
    int countRelatedScreen(@Param("screenCode") String screenCode);

    /**
     * 메소드명 : selectInquiries
     * 하는 일  : Inquiries 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param requesterId SQL #{requesterId} 에 바인딩되는 값
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] InquiryAdminService, InquiryService 에서 호출
     * </pre>
     */
    List<Inquiry> selectInquiries(@Param("requesterId") Long requesterId, @Param("condition") InquirySearchRequest condition);

    /**
     * 메소드명 : countInquiries
     * 하는 일  : Inquiries 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param requesterId SQL #{requesterId} 에 바인딩되는 값
     * @param condition SQL #{condition} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] InquiryAdminService, InquiryService 에서 호출
     * </pre>
     */
    long countInquiries(@Param("requesterId") Long requesterId, @Param("condition") InquirySearchRequest condition);

    /**
     * 메소드명 : selectInquiry
     * 하는 일  : Inquiry 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param requesterId SQL #{requesterId} 에 바인딩되는 값
     * @param inquiryId SQL #{inquiryId} 에 바인딩되는 값
     * @return Inquiry
     * <pre>
     *  [사용처] InquiryAdminService, InquiryService 에서 호출
     * </pre>
     */
    Inquiry selectInquiry(@Param("requesterId") Long requesterId, @Param("inquiryId") Long inquiryId);

    /**
     * 메소드명 : insertInquiry
     * 하는 일  : Inquiry 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param inquiry SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] InquiryService 에서 호출
     * </pre>
     */
    int insertInquiry(Inquiry inquiry);

    /**
     * 메소드명 : updateInquiry
     * 하는 일  : Inquiry 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param inquiry SQL #{inquiry} 에 바인딩되는 값
     * @param version SQL #{version} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] InquiryService 에서 호출
     * </pre>
     */
    int updateInquiry(@Param("inquiry") Inquiry inquiry, @Param("version") LocalDateTime version);

    /**
     * 메소드명 : cancelInquiry
     * 하는 일  : Inquiry 취소 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param requesterId SQL #{requesterId} 에 바인딩되는 값
     * @param inquiryId SQL #{inquiryId} 에 바인딩되는 값
     * @param version SQL #{version} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] InquiryService 에서 호출
     * </pre>
     */
    int cancelInquiry(@Param("requesterId") Long requesterId, @Param("inquiryId") Long inquiryId,
                      @Param("version") LocalDateTime version, @Param("updatedBy") String updatedBy);

    int closeInquiry(@Param("requesterId") Long requesterId, @Param("inquiryId") Long inquiryId,
                     @Param("version") LocalDateTime version, @Param("updatedBy") String updatedBy);

    int closeAnsweredBefore(@Param("cutoff") LocalDateTime cutoff, @Param("updatedBy") String updatedBy);
}

/* [코드 리뷰] SQL의 소유자 조건은 관리자에게도 동일하다. 기능 권한 판정은 문의 도메인 전용으로 한정한다.
 * [초보자 핵심 개념] Param은 XML 파라미터 이름이다. UPDATE 건수 0은 경쟁 요청 또는 조건 불일치다. */
