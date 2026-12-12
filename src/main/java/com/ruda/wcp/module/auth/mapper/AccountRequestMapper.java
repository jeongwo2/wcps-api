package com.ruda.wcp.module.auth.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.module.auth.dto.request.AccountRequestSearchRequest;
import com.ruda.wcp.module.auth.model.AccountRequest;

/**
 * 로그인 전 계정 요청 데이터 접근.
 */
@Mapper
public interface AccountRequestMapper {
    /**
     * 메소드명 : insertRequest
     * 하는 일  : Request 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param request SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] AccountRequestService, LeaveService, StandardService 에서 호출
     * </pre>
     */
    int insertRequest(AccountRequest request);

    /**
     * 메소드명 : countRecentByEmail
     * 하는 일  : Recent By Email 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param email SQL #{email} 에 바인딩되는 값
     * @param since SQL #{since} 에 바인딩되는 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] AccountRequestService 에서 호출
     * </pre>
     */
    long countRecentByEmail(@Param("email") String email, @Param("since") LocalDateTime since);

    /**
     * 메소드명 : countRequests
     * 하는 일  : Requests 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] AccountRequestService 에서 호출
     * </pre>
     */
    long countRequests(AccountRequestSearchRequest condition);

    /**
     * 메소드명 : selectRequests
     * 하는 일  : Requests 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] AccountRequestService 에서 호출
     * </pre>
     */
    List<AccountRequest> selectRequests(AccountRequestSearchRequest condition);

    /**
     * 메소드명 : selectRequest
     * 하는 일  : Request 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authRequestId SQL #{authRequestId} 에 바인딩되는 값
     * @return AccountRequest
     * <pre>
     *  [사용처] AccountRequestService 에서 호출
     * </pre>
     */
    AccountRequest selectRequest(@Param("authRequestId") Long authRequestId);

    /**
     * 메소드명 : lockRequestStatus
     * 하는 일  : Request Status 행 잠금 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authRequestId SQL #{authRequestId} 에 바인딩되는 값
     * @return String
     * <pre>
     *  [사용처] AccountRequestService 에서 호출
     * </pre>
     */
    String lockRequestStatus(@Param("authRequestId") Long authRequestId);

    /**
     * 메소드명 : updateRequestStatus
     * 하는 일  : Request Status 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param authRequestId SQL #{authRequestId} 에 바인딩되는 값
     * @param statusCode SQL #{statusCode} 에 바인딩되는 값
     * @param adminComment SQL #{adminComment} 에 바인딩되는 값
     * @param processedBy SQL #{processedBy} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] AccountRequestService 에서 호출
     * </pre>
     */
    int updateRequestStatus(
            @Param("authRequestId") Long authRequestId,
            @Param("statusCode") String statusCode,
            @Param("adminComment") String adminComment,
            @Param("processedBy") String processedBy,
            @Param("updatedBy") String updatedBy);

    int deleteClosedBefore(@Param("cutoff") LocalDateTime cutoff);
}
