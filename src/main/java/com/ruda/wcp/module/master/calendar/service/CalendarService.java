package com.ruda.wcp.module.master.calendar.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.response.PageResponse;
import com.ruda.wcp.module.master.calendar.CalendarErrorCode;
import com.ruda.wcp.module.master.calendar.dto.request.CalendarSaveRequest;
import com.ruda.wcp.module.master.calendar.dto.request.CalendarSearchRequest;
import com.ruda.wcp.module.master.calendar.dto.response.CalendarResponse;
import com.ruda.wcp.module.master.calendar.mapper.CalendarMapper;
import com.ruda.wcp.module.master.calendar.model.BusinessCalendar;
import com.ruda.wcp.shared.auth.AdministratorChecker;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/* ============================================================================
 * 파일명: com.ruda.wcp.module.master.calendar.service.CalendarService
 * 프로그램 목적: 공휴일(휴일·회계기간·마감일) 조회·등록·수정·삭제
 *  - 업무 설명: 최고관리자만 접근한다.
 * -----------------------------------------------------------------------
 * 변경이력
 * -----------------------------------------------------------------------
 * 2026.11.15  WCPS    최초작성
 * ============================================================================
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CalendarService {

    private final CalendarMapper calendarMapper;
    private final AdministratorChecker administratorChecker;

    /**
     * 메소드명 : getCalendars
     * 하는 일  : 업무 캘린더(휴일·마감일 등) 목록을 검색·페이징 조회한다.
     * @param condition 검색 조건·페이지 정보
     * @return 목록과 전체 건수
     * @throws BusinessException COM_403
     * <pre>
     *  [사용처] CalendarController.getCalendars
     * </pre>
     */
    public PageResponse<CalendarResponse> getCalendars(CalendarSearchRequest condition) {
        administratorChecker.requireAdministrator();
        long totalCount = calendarMapper.countCalendarList(condition);
        if (totalCount == 0) {
            return PageResponse.of(List.of(), 0, condition);
        }
        List<CalendarResponse> content = calendarMapper.selectCalendarList(condition).stream().map(CalendarResponse::from).toList();
        return PageResponse.of(content, totalCount, condition);
    }

    /**
     * 메소드명 : createCalendar
     * 하는 일  : 일정을 등록한다. 종료일이 시작일보다 빠르면 거부한다.
     * @param request 일정 등록 요청
     * @return 등록된 일정
     * @throws BusinessException CALENDAR_INVALID_PERIOD, COM_403
     * <pre>
     *  [사용처] CalendarController.createCalendar
     * </pre>
     */
    @Transactional
    public CalendarResponse createCalendar(CalendarSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        requireValidPeriod(request);
        BusinessCalendar calendar = request.toModel(null);
        calendar.markCreatedBy(loginId);
        calendarMapper.insertCalendar(calendar);
        log.info("[캘린더] 일정 등록 완료: calId={}", calendar.getCalId());
        return CalendarResponse.from(findCalendar(calendar.getCalId()));
    }

    /**
     * 메소드명 : updateCalendar
     * 하는 일  : 일정을 수정한다. 대상이 있는지와 기간 규칙을 다시 확인한다.
     * @param calId 일정 PK
     * @param request 일정 수정 요청
     * @return 수정된 일정
     * @throws BusinessException CALENDAR_NOT_FOUND, CALENDAR_INVALID_PERIOD, COM_403
     * <pre>
     *  [사용처] CalendarController.updateCalendar
     * </pre>
     */
    @Transactional
    public CalendarResponse updateCalendar(Long calId, CalendarSaveRequest request) {
        String loginId = administratorChecker.requireAdministrator();
        findCalendar(calId);
        requireValidPeriod(request);
        BusinessCalendar calendar = request.toModel(calId);
        calendar.markUpdatedBy(loginId);
        calendarMapper.updateCalendar(calendar);
        log.info("[캘린더] 일정 수정 완료: calId={}", calId);
        return CalendarResponse.from(findCalendar(calId));
    }

    /**
     * 메소드명 : deleteCalendar
     * 하는 일  : 일정을 삭제한다. 삭제된 행이 없으면 대상이 없는 것으로 본다.
     * @param calId 일정 PK
     * @throws BusinessException CALENDAR_NOT_FOUND, COM_403
     * <pre>
     *  [사용처] CalendarController.deleteCalendar
     * </pre>
     */
    @Transactional
    public void deleteCalendar(Long calId) {
        administratorChecker.requireAdministrator();
        if (calendarMapper.deleteCalendar(calId) == 0) {
            throw new BusinessException(CalendarErrorCode.CALENDAR_NOT_FOUND);
        }
        log.info("[캘린더] 일정 삭제 완료: calId={}", calId);
    }

    /**
     * 메소드명 : requireValidPeriod
     * 하는 일  : 종료일이 시작일보다 빠른지 검사한다.
     * @param request 일정 저장 요청
     * @throws BusinessException CALENDAR_INVALID_PERIOD
     * <pre>
     *  [사용처] createCalendar, updateCalendar
     * </pre>
     */
    private void requireValidPeriod(CalendarSaveRequest request) {
        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BusinessException(CalendarErrorCode.CALENDAR_INVALID_PERIOD);
        }
    }

    /**
     * 메소드명 : findCalendar
     * 하는 일  : 일정 1건을 조회하고 없으면 예외를 던진다.
     * @param calId 일정 PK
     * @return 일정
     * @throws BusinessException CALENDAR_NOT_FOUND
     * <pre>
     *  [사용처] create·update 후 응답 조립
     * </pre>
     */
    private BusinessCalendar findCalendar(Long calId) {
        return calendarMapper.selectCalendar(calId).orElseThrow(() -> new BusinessException(CalendarErrorCode.CALENDAR_NOT_FOUND));
    }
}

/* ============================================================================
 * [코드 리뷰] 업무 달력 서비스. 데이터 흐름: 관리자 확인 → 기간(시작≤종료) 검증 → 저장 → 조회 응답.
 * - 단순 CRUD 이므로 업무 규칙은 기간 검증 한 가지다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 기간 검증: 시작일이 종료일보다 늦은 요청을 서버에서 걸러낸다(화면 검증과 별개).
 * 2) 관리자 전용 서비스: 첫 줄에서 AdministratorChecker 로 인가를 확인한다.
 * ============================================================================
 */
