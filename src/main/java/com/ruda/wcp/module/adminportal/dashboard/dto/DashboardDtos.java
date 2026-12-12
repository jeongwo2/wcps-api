package com.ruda.wcp.module.adminportal.dashboard.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import com.ruda.wcp.global.util.CamelHashMap;

/**
 * 관리자 홈·통계·메뉴 미리보기 응답 모음. 읽기 전용 집계 값이라 한 파일에 두고,
 * 각 응답은 Mapper 의 CamelHashMap 결과를 from() 으로 변환한다.
 */
public final class DashboardDtos {

    private DashboardDtos() {
    }

    /** 처리 대기 건수 모음. */
    public record Pending(int leaveRequests, int standardRequests, int inquiries, int failedBatches) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(DashboardDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static Pending from(CamelHashMap row) {
            return new Pending(row.getInt("leaveRequests", 0), row.getInt("standardRequests", 0), row.getInt("inquiries", 0),
                    row.getInt("failedBatches", 0));
        }
    }

    /** 최근 오류 1건(요약). 스택트레이스·요청 값은 담지 않는다. */
    public record RecentError(Long id, String traceId, String url, String method, Integer status, String errorCode,
            String processStatus, LocalDateTime occurredAt) {
    /**
     * 메소드명 : from
     * 하는 일  : 조회 행·모델을 응답 DTO(DashboardDtos)로 변환한다. 화면에 필요한 값만 담고 내부 컬럼은 노출하지 않는다.
     * @param row 입력값
     * @return 응답 DTO
     * <pre>
     *  [사용처] Service 의 조회 결과 변환
     * </pre>
     */
        public static RecentError from(CamelHashMap row) {
            return new RecentError(row.getLong("sysLogId"), row.getString("traceId"), row.getString("reqUrl"), row.getString("httpMethod"),
                    row.getInteger("httpStatus"), row.getString("errorCode"), row.getString("processStatusCode"), row.getLocalDateTime("createdAt"));
        }
    }

    /** 관리자 홈: 처리 대기, 오늘 로그인 성공 수, 최근 오류 5건. */
    public record Home(Pending pending, int todayLogins, List<RecentError> recentErrors) {
    }

    /** 일별 로그인(성공·실패). */
    public record LoginDay(LocalDate date, int success, int fail) {
    }

    /** 일별 건수(게시글 등). */
    public record DayCount(LocalDate date, int count) {
    }

    /** 상태별 건수. */
    public record KeyCount(String key, int count) {
    }

    /** 통계 대시보드: 기간(from ~ to)의 접속·게시글·결재·근태·알림·휴가 지표. */
    public record Statistics(LocalDate from, LocalDate to, List<LoginDay> logins, List<DayCount> posts, List<KeyCount> approvals,
            List<KeyCount> attendance, List<KeyCount> notifications, List<KeyCount> leaves) {
    }

    /** 사용자별 메뉴 노출 미리보기 1건(로그인 시 받는 메뉴와 같은 기준). */
    public record MenuItem(Long id, Long parentId, String code, String name, String type, String url, Integer sortOrder) {
    }
}
