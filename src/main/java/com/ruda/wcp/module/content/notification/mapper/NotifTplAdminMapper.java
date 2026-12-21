package com.ruda.wcp.module.content.notification.mapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.module.content.notification.dto.NotifTplRequests;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.content.notification.mapper.NotifTplAdminMapper
 * 프로그램 목적: 알림 템플릿 관리(CSM_MSG_TPL) 데이터 접근. SQL 호출만 하고 업무 판단은 Service 가 한다.
 * 연결 XML  : resources/mapper/content/notification/NotifTplAdminMapper.xml
 * 변경이력: 2026.12.15  WCPS    최초작성
 * ============================================================================
 */
@Mapper
public interface NotifTplAdminMapper {

    /** 템플릿 목록(한국어 행만, 코드순). channelLike/legacyType 은 채널 조건(없으면 null) */
    List<CamelHashMap> selectTplList(@Param("c") NotifTplRequests.TplSearch c, @Param("channelLike") String channelLike,
            @Param("legacyType") String legacyType, @Param("limit") int limit, @Param("offset") long offset);

    long countTplList(@Param("c") NotifTplRequests.TplSearch c, @Param("channelLike") String channelLike, @Param("legacyType") String legacyType);

    /** 사용/중지 전체 건수 */
    Optional<CamelHashMap> selectTplCounts();

    Optional<CamelHashMap> selectTplDetail(@Param("tplId") Long tplId);

    /** 수정 직전 행 잠금(FOR UPDATE) */
    Optional<CamelHashMap> selectTplForUpdate(@Param("tplId") Long tplId);

    long countByCode(@Param("tplCode") String tplCode);

    void insertTpl(@Param("row") CamelHashMap row);

    int updateTpl(@Param("tplId") Long tplId, @Param("row") CamelHashMap row, @Param("version") LocalDateTime version);

    int updateTplUse(@Param("tplId") Long tplId, @Param("useYn") String useYn, @Param("version") LocalDateTime version, @Param("actor") String actor);

    /** 최근 N일 발송·실패·대기 건수 */
    Optional<CamelHashMap> selectTplUsage(@Param("tplId") Long tplId, @Param("since") LocalDateTime since);

    /** 로그인 사용자 본인의 이름·이메일·휴대폰(직원 연결 시 직원 값 우선) */
    Optional<CamelHashMap> selectMe(@Param("loginId") String loginId);

    /** 본인 테스트 발송 횟수(요청 단위). since 이후 */
    long countTestSend(@Param("loginId") String loginId, @Param("since") LocalDateTime since);

    void insertHis(@Param("row") CamelHashMap row);

    List<CamelHashMap> selectHistories(@Param("tplId") Long tplId, @Param("c") NotifTplRequests.HistSearch c, @Param("from") LocalDateTime from,
            @Param("toExcl") LocalDateTime toExcl, @Param("limit") int limit, @Param("offset") long offset);

    long countHistories(@Param("tplId") Long tplId, @Param("c") NotifTplRequests.HistSearch c, @Param("from") LocalDateTime from,
            @Param("toExcl") LocalDateTime toExcl);

    /** 채널 공통 설정(NOTIF 분류) 전체 */
    List<CamelHashMap> selectConfigs();

    /** 설정 저장 직전 행 잠금 */
    List<CamelHashMap> selectConfigsForUpdate();

    int updateConfig(@Param("key") String key, @Param("val") String val, @Param("actor") String actor);

    void insertConfig(@Param("key") String key, @Param("val") String val, @Param("type") String type, @Param("desc") String desc,
            @Param("actor") String actor);
}
