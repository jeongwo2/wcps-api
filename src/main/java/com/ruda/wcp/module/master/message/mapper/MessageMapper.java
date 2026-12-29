package com.ruda.wcp.module.master.message.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.master.message.dto.request.MessageSearchRequest;
import com.ruda.wcp.module.master.message.model.Message;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.message.mapper.MessageMapper
 * 프로그램 목적: 공통메시지 SQL 연결 (SQL: resources/mapper/master/message/MessageMapper.xml). 목록은 코드별로 묶은 조인성 조회라 CamelHashMap
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface MessageMapper {

    /**
     * 메소드명 : selectMessageList
     * 하는 일  : Message 목록 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 조회 목록
     * <pre>
     *  [사용처] MessageService 에서 호출
     * </pre>
     */
    List<CamelHashMap> selectMessageList(MessageSearchRequest condition);

    /**
     * 메소드명 : countMessageList
     * 하는 일  : Message 목록 건수 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param condition SQL 바인딩 값
     * @return 건수 또는 PK
     * <pre>
     *  [사용처] MessageService 에서 호출
     * </pre>
     */
    long countMessageList(MessageSearchRequest condition);

    List<CamelHashMap> selectMessageExport(MessageSearchRequest condition);

    /**
     * 메소드명 : selectMessageSummary
     * 하는 일  : Message Summary 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param msgCode SQL #{msgCode} 에 바인딩되는 값
     * @return CamelHashMap
     * <pre>
     *  [사용처] MessageService 에서 호출
     * </pre>
     */
    CamelHashMap selectMessageSummary(@Param("msgCode") String msgCode);

    /**
     * 메소드명 : selectMessageRows
     * 하는 일  : Message Rows 조회 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param msgCode SQL #{msgCode} 에 바인딩되는 값
     * @return 조회 목록
     * <pre>
     *  [사용처] MessageService 에서 호출
     * </pre>
     */
    Long selectPlatformSystemId();

    Message lockMessageById(@Param("id") Long id);

    List<Message> lockMessageRows(@Param("msgCode") String msgCode);

    List<Message> selectMessageRows(@Param("msgCode") String msgCode);

    /**
     * 메소드명 : insertMessage
     * 하는 일  : Message 등록 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param message SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] MessageService 에서 호출
     * </pre>
     */
    int insertMessage(Message message);

    /**
     * 메소드명 : updateMessage
     * 하는 일  : Message 수정 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param message SQL 바인딩 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] MessageService 에서 호출
     * </pre>
     */
    int updateMessage(Message message);

    /**
     * 메소드명 : deleteMessage
     * 하는 일  : Message 삭제 쿼리. 같은 id 의 XML SQL(#{} 바인딩)과 연결된다.
     * @param msgCode SQL #{msgCode} 에 바인딩되는 값
     * @param langCode SQL #{langCode} 에 바인딩되는 값
     * @return 영향 받은 행 수
     * <pre>
     *  [사용처] MessageService 에서 호출
     * </pre>
     */
    int deleteMessage(@Param("msgCode") String msgCode, @Param("langCode") String langCode);
}
