package com.ruda.wcp.module.content.notification.mapper;

import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.notification.dto.request.NotificationHistorySearchRequest;
import com.ruda.wcp.module.content.notification.dto.request.NotificationTemplateSearchRequest;
import com.ruda.wcp.module.content.notification.model.NotificationTemplate;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.mapper.NotificationMapper
 * 프로그램 목적: 알림 템플릿·발송 이력 SQL 연결 (SQL: resources/mapper/content/notification/NotificationMapper.xml)
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface NotificationMapper {

    /**
     * 메소드명 : selectTemplateList
     * 하는 일  : Template 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    List<NotificationTemplate> selectTemplateList(NotificationTemplateSearchRequest condition);

    /**
     * 메소드명 : countTemplateList
     * 하는 일  : Template 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    long countTemplateList(NotificationTemplateSearchRequest condition);

    /**
     * 메소드명 : selectTemplate
     * 하는 일  : Template 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param ntcnTmplId SQL #{ntcnTmplId} 에 바인딩되는 값
     * @return 조회 결과(없으면 빈 Optional)
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    Optional<NotificationTemplate> selectTemplate(@Param("ntcnTmplId") Long ntcnTmplId);

    /**
     * 메소드명 : countTemplateByCode
     * 하는 일  : Template By Code 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param tmplCode SQL #{tmplCode} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    int countTemplateByCode(@Param("tmplCode") String tmplCode);

    /**
     * 메소드명 : countHistoryByTemplate
     * 하는 일  : History By Template 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param ntcnTmplId SQL #{ntcnTmplId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    int countHistoryByTemplate(@Param("ntcnTmplId") Long ntcnTmplId);

    /**
     * 메소드명 : insertTemplate
     * 하는 일  : Template 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param template SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    int insertTemplate(NotificationTemplate template);

    /**
     * 메소드명 : updateTemplate
     * 하는 일  : Template 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param template SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    int updateTemplate(NotificationTemplate template);

    /**
     * 메소드명 : deleteTemplate
     * 하는 일  : Template 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param ntcnTmplId SQL #{ntcnTmplId} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    int deleteTemplate(@Param("ntcnTmplId") Long ntcnTmplId);

    /**
     * 메소드명 : selectHistoryList
     * 하는 일  : History 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectHistoryList(NotificationHistorySearchRequest condition);

    /**
     * 메소드명 : countHistoryList
     * 하는 일  : History 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    long countHistoryList(NotificationHistorySearchRequest condition);

    CamelHashMap selectDelivery(@Param("id") long id);

    List<CamelHashMap> summarizeDeliveries(NotificationHistorySearchRequest condition);

    /**
     * 메소드명 : requestRetry
     * 하는 일  : request Retry 실행 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param ntcnHisId SQL #{ntcnHisId} 에 바인딩되는 값
     * @param updatedBy SQL #{updatedBy} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] NotificationService 에서 호출
     * </pre>
     */
    int requestRetry(@Param("ntcnHisId") Long ntcnHisId, @Param("updatedBy") String updatedBy);
}
