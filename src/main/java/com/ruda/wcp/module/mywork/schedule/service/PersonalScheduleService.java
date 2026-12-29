package com.ruda.wcp.module.mywork.schedule.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.api.PageCondition;
import com.ruda.wcp.global.api.PageResponse;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.global.validation.YesNo;
import com.ruda.wcp.module.mywork.schedule.dto.request.PersonalScheduleDateRequest;
import com.ruda.wcp.module.mywork.schedule.dto.request.PersonalScheduleRequest;
import com.ruda.wcp.module.mywork.schedule.dto.response.PersonalScheduleResponse;
import com.ruda.wcp.module.mywork.schedule.mapper.PersonalScheduleMapper;
import com.ruda.wcp.module.mywork.schedule.model.PersonalSchedule;
import com.ruda.wcp.global.security.UserIdResolver;
import com.ruda.wcp.global.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;

/* 파일명: PersonalScheduleService.java
 * 목적: 로그인 사용자 본인의 일정만 관리한다.
 * 주요 기능: 월별 조회, 등록, 할 일 완료 전환, 삭제.
 * 순서: 사용자 확인 → 입력 검증 → 소유자 조건 SQL → 응답.
 * 변경이력: 2026.11.18 신규 작성.
 */
@Service // 개인 일정 업무 서비스
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PersonalScheduleService {
    private final PersonalScheduleMapper mapper;
    private final UserIdResolver userIdResolver; // 로그인 사용자 PK 조회(공통)
    private final CurrentUserProvider currentUserProvider;

    /** 월별 본인 일정 조회. */
    public List<PersonalScheduleResponse> list(String month) {
        YearMonth value = DateTimeUtils.parseYearMonth(month)
                .orElseThrow(() -> new BusinessException(CommonErrorCode.INVALID_INPUT));
        if (value.getYear() < 1 || value.getYear() > 9999) throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        return mapper.list(userId, value.atDay(1), value.atEndOfMonth()).stream()
                .map(PersonalScheduleResponse::from).toList();
    }

    /** 로그인 사용자 소유 일정의 상세 정보만 반환한다. */
    public PersonalScheduleResponse get(Long id) {
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        PersonalSchedule item = mapper.find(userId, id);
        if (item == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        return PersonalScheduleResponse.from(item);
    }

    /** 기존 개인 일정 테이블에서 본인 할 일만 검색한다. */
    public PageResponse<PersonalScheduleResponse> todos(String status, LocalDate dueFrom, LocalDate dueTo,
            String priorityCode, String keyword, int page, int size, String sort) {
        if (page < 1 || page > PageCondition.MAX_PAGE || size < 1 || size > PageCondition.MAX_SIZE
                || (dueFrom != null && dueTo != null && dueFrom.isAfter(dueTo))
                || (priorityCode != null && !priorityCode.isBlank())) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        PageCondition paging = new PageCondition();
        paging.setPage(page);
        paging.setSize(size);
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        String search = keyword == null || keyword.isBlank() ? null : keyword.trim();
        long total = mapper.countTodos(userId, status, dueFrom, dueTo, search);
        return PageResponse.ofLoaded(total, paging, () -> mapper.listTodos(userId, status, dueFrom, dueTo,
                search, sort, size, paging.getOffset()).stream().map(PersonalScheduleResponse::from).toList());
    }

    /** 로그인 사용자 소유 일정 등록. */
    @Transactional
    public PersonalScheduleResponse add(PersonalScheduleRequest request) {
        String loginId = currentUserProvider.getLoginId();
        PersonalSchedule item = request.toModel();
        item.setUserId(userIdResolver.requireUserId(loginId));
        item.setDoneYn(YesNo.N);
        item.markCreatedBy(loginId);
        if (mapper.insert(item) != 1) throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        return PersonalScheduleResponse.from(item);
    }

    /** 본인 할 일의 완료 상태를 원자적으로 전환한다. */
    @Transactional
    public PersonalScheduleResponse toggle(Long id) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        if (mapper.toggle(userId, id, loginId) != 1) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        PersonalSchedule item = mapper.find(userId, id);
        if (item == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        return PersonalScheduleResponse.from(item);
    }

    /** 본인 일정만 삭제한다. */
    @Transactional
    public void delete(Long id) {
        Long userId = userIdResolver.requireUserId(currentUserProvider.getLoginId());
        if (mapper.delete(userId, id) != 1) throw new BusinessException(CommonErrorCode.NOT_FOUND);
    }

    /**
     * 본인 일정의 날짜·시간만 변경하고 제목·완료 상태는 보존한다.
     * @param id 이동할 일정 ID
     * @param request 검증된 이동 날짜·시간
     * @return 변경 후 일정
     * @throws BusinessException 일정이 없거나 로그인 사용자 소유가 아닌 경우
     */
    @Transactional // 이동과 변경 결과 조회를 같은 트랜잭션에서 처리
    public PersonalScheduleResponse move(Long id, PersonalScheduleDateRequest request) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = userIdResolver.requireUserId(loginId);
        String time = request.time() == null || request.time().isBlank() ? null : request.time();
        if (mapper.move(userId, id, request.date(), time, loginId) != 1) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        PersonalSchedule item = mapper.find(userId, id);
        if (item == null) throw new BusinessException(CommonErrorCode.NOT_FOUND);
        return PersonalScheduleResponse.from(item);
    }

}

/* [코드 리뷰] 요청의 소유자 ID를 신뢰하지 않고 인증 사용자와 SQL 조건으로 제한한다.
 * [초보자 핵심 개념] 트랜잭션은 관련 DB 변경을 묶는다. YearMonth는 월 범위를 표현한다.
 */
