package com.ruda.wcp.module.content.notification.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import com.ruda.wcp.global.util.CamelHashMap;

/* 파일명: PortalMessageMapper.java
 * 목적: 사용자 포털 알림함(tb_ntcn_his 화면 알림)·수신 설정(tb_user_ntcn_setting) SQL 연결.
 * 순서: 서비스 → Mapper → XML(mapper/content/notification/PortalMessageMapper.xml). 모든 SQL 은 수신자 본인 조건을 가진다.
 * 변경이력: 2026.12.23 알림함 운영 API 신규 작성.
 */
@Mapper
public interface PortalMessageMapper {
    /** 본인 화면 알림 목록(최신순, 최대 200건). type·unreadOnly 는 선택 조건. */
    List<CamelHashMap> selectMessages(@Param("userId") Long userId, @Param("type") String type,
            @Param("unreadOnly") boolean unreadOnly);

    /** 본인 알림 중 읽지 않은 건만 읽음 처리한다. 반환값은 처리 건수. */
    int markRead(@Param("userId") Long userId, @Param("ids") List<Long> ids, @Param("loginId") String loginId);

    /** 본인 화면 알림을 삭제한다. 반환값은 삭제 건수. */
    int deleteMessages(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    /** 본인 수신 설정 전체(유형별 화면 알림·이메일 여부). */
    List<CamelHashMap> selectSettings(@Param("userId") Long userId);

    /** 유형별 수신 설정을 수정한다. 반환값이 0이면 아직 행이 없다. */
    int updateSetting(@Param("userId") Long userId, @Param("category") String category,
            @Param("webYn") String webYn, @Param("mailYn") String mailYn, @Param("loginId") String loginId);

    /** 유형별 수신 설정을 처음 저장한다. */
    int insertSetting(@Param("userId") Long userId, @Param("category") String category,
            @Param("webYn") String webYn, @Param("mailYn") String mailYn, @Param("loginId") String loginId);
}

/* [코드 리뷰] 업데이트 후 0건이면 삽입하는 방식이라 DB 종류(H2/MariaDB)에 상관없이 동작한다.
 * [초보자 핵심 개념] @Param 이름이 XML 의 #{} 이름과 같아야 한다.
 */
