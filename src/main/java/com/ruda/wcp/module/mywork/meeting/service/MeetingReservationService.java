package com.ruda.wcp.module.mywork.meeting.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ruda.wcp.global.exception.BusinessException;
import com.ruda.wcp.global.exception.CommonErrorCode;
import com.ruda.wcp.global.util.CamelHashMap;
import com.ruda.wcp.global.util.DateTimeUtils;
import com.ruda.wcp.module.mywork.meeting.MeetingErrorCode;
import com.ruda.wcp.module.mywork.meeting.dto.request.MeetingReservationRequest;
import com.ruda.wcp.module.mywork.meeting.dto.response.MeetingAttendeeResponse;
import com.ruda.wcp.module.mywork.meeting.dto.response.MeetingReservationResponse;
import com.ruda.wcp.module.mywork.meeting.dto.response.MeetingRoomResponse;
import com.ruda.wcp.module.mywork.meeting.mapper.MeetingReservationMapper;
import com.ruda.wcp.module.mywork.meeting.model.MeetingReservation;
import com.ruda.wcp.global.security.CurrentUserProvider;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * 파일명: MeetingReservationService.java
 * 프로그램 목적: 회의실 시간표 조회와 로그인 사용자의 예약 등록·수정·취소.
 * 주요 기능: 1) 회의실·하루 예약 조회  2) 내 예약  3) 참석자 검색  4) 예약 CRUD(시간 겹침·운영 시간·수용 인원 검증, 개인 일정 연동)
 * 변경이력: 2026.11.22 신규 작성.
 */
@Slf4j
@Service // 회의실 예약 업무 서비스
@RequiredArgsConstructor
@Transactional(readOnly = true) // 기본은 조회 전용, 변경 메서드만 @Transactional 로 덮어쓴다
public class MeetingReservationService {
    private static final int SLOT_MINUTES = 30;
    private static final int MAX_ATTENDEES = 19;

    private final MeetingReservationMapper mapper;
    private final CurrentUserProvider currentUserProvider;

    /** 회의실 목록과 조회 일자의 예약확정 건. */
    public List<MeetingRoomResponse> rooms(LocalDate date, String clientIp) {
        Long viewerId = user().getLong("userId");
        var byRoom = mapper.selectReservationsByDate(date).stream()
                .map(row -> MeetingReservationResponse.from(row, viewerId))
                .collect(Collectors.groupingBy(MeetingReservationResponse::roomId));
        return mapper.selectRooms().stream()
                .map(room -> MeetingRoomResponse.from(room, byRoom.getOrDefault(room.getLong("roomId"), List.of())))
                .toList();
    }

    /** 내 예약. view: UPCOMING 예정 / PAST 지난 / ALL 전체(취소 포함). */
    public List<MeetingReservationResponse> mine(String view, String clientIp) {
        Long userId = user().getLong("userId");
        return mapper.selectMine(userId, DateTimeUtils.today(), view).stream()
                .map(row -> MeetingReservationResponse.from(row, userId)).toList();
    }

    /** 참석자 후보 검색(이름 부분 일치). */
    public List<MeetingAttendeeResponse> searchAttendees(String keyword, String clientIp) {
        String trimmed = StringUtils.trimToEmpty(keyword);
        if (trimmed.isEmpty()) {
            throw new BusinessException(CommonErrorCode.INVALID_INPUT);
        }
        return mapper.searchAttendees(trimmed, user().getLong("userId")).stream().map(MeetingAttendeeResponse::from).toList();
    }

    @Transactional
    public MeetingReservationResponse create(MeetingReservationRequest input, String clientIp) {
        String loginId = currentUserProvider.getLoginId();
        CamelHashMap user = user();
        MeetingReservation reservation = buildAndValidate(input, user, null);
        reservation.markCreatedBy(loginId);
        mapper.deleteCanceledSlot(reservation.getRoomId(), reservation.getRsvDate(), reservation.getStartHm(), reservation.getEndHm(), null);
        if (mapper.insert(reservation) != 1) {
            throw new BusinessException(CommonErrorCode.INTERNAL_ERROR);
        }
        if (Boolean.TRUE.equals(input.syncCalendar())) {
            syncInsert(reservation, input, loginId);
        }
        log.info("[회의실] 예약 등록: rsvId={}", reservation.getRsvId());
        return reload(reservation.getRsvId(), user.getLong("userId"));
    }

    @Transactional
    public MeetingReservationResponse update(Long reservationId, MeetingReservationRequest input, String clientIp) {
        String loginId = currentUserProvider.getLoginId();
        CamelHashMap user = user();
        Long userId = user.getLong("userId");
        requireOwnUpcoming(reservationId, userId);
        MeetingReservation reservation = buildAndValidate(input, user, reservationId);
        reservation.setRsvId(reservationId);
        reservation.markUpdatedBy(loginId);
        mapper.deleteCanceledSlot(reservation.getRoomId(), reservation.getRsvDate(), reservation.getStartHm(), reservation.getEndHm(), reservationId);
        if (mapper.update(reservation) != 1) {
            throw new BusinessException(MeetingErrorCode.NOT_CANCELLABLE);
        }
        // 일정 연동은 수정 요청 값을 따른다: 켜져 있으면 갱신(없으면 등록), 꺼져 있으면 삭제
        if (Boolean.TRUE.equals(input.syncCalendar())) {
            if (mapper.updateSchedule(userId, reservation.getTitle(), reservation.getRsvDate(), time(reservation.getStartHm()),
                    scheduleMemo(reservation, input), reservationId, loginId) == 0) {
                syncInsert(reservation, input, loginId);
            }
        } else {
            mapper.deleteSchedule(userId, reservationId);
        }
        log.info("[회의실] 예약 수정: rsvId={}", reservationId);
        return reload(reservationId, userId);
    }

    @Transactional
    public void cancel(Long reservationId, String clientIp) {
        String loginId = currentUserProvider.getLoginId();
        Long userId = user().getLong("userId");
        requireOwnUpcoming(reservationId, userId);
        if (mapper.cancel(reservationId, userId, loginId) != 1) {
            throw new BusinessException(MeetingErrorCode.NOT_CANCELLABLE);
        }
        mapper.deleteSchedule(userId, reservationId);
        log.info("[회의실] 예약 취소: rsvId={}", reservationId);
    }

    // ------------------------------------------------------------------------
    // [내부] 검증 · 변환
    // ------------------------------------------------------------------------

    /** 입력 검증(날짜·30분 단위·운영 시간·수용 인원·참석자·시간 겹침) 후 저장용 모델을 만든다. 회의실 행을 잠가 동시 예약을 직렬화한다. */
    private MeetingReservation buildAndValidate(MeetingReservationRequest input, CamelHashMap user, Long excludeId) {
        CamelHashMap room = mapper.lockRoom(input.roomId()).orElseThrow(() -> new BusinessException(MeetingErrorCode.ROOM_NOT_FOUND));
        String startHm = hm(input.start());
        String endHm = hm(input.end());
        var meta = MeetingRoomResponse.meta(room.getString("roomMetaJson"));
        if (input.date().isBefore(DateTimeUtils.today()) || !slotUnit(startHm) || !slotUnit(endHm) || startHm.compareTo(endHm) >= 0
                || startHm.compareTo(MeetingRoomResponse.openHm(meta)) < 0 || endHm.compareTo(MeetingRoomResponse.closeHm(meta)) > 0) {
            throw new BusinessException(MeetingErrorCode.INVALID_TIME);
        }
        Long ownerId = user.getLong("userId");
        List<Long> attendeeIds = attendees(input.attendeeIds(), ownerId);
        if (attendeeIds.size() + 1 > room.getInt("capacity", 1)) {
            throw new BusinessException(MeetingErrorCode.OVER_CAPACITY);
        }
        if (!attendeeIds.isEmpty() && mapper.countActiveUsers(attendeeIds) != attendeeIds.size()) {
            throw new BusinessException(MeetingErrorCode.ATTENDEE_INVALID);
        }
        if (mapper.countOverlap(input.roomId(), input.date(), startHm, endHm, excludeId) > 0) {
            throw new BusinessException(MeetingErrorCode.SLOT_CONFLICT);
        }
        MeetingReservation reservation = new MeetingReservation();
        reservation.setRoomId(input.roomId());
        reservation.setUserId(ownerId);
        reservation.setDeptId(user.getLong("deptId"));
        reservation.setRsvDate(input.date());
        reservation.setStartHm(startHm);
        reservation.setEndHm(endHm);
        reservation.setTitle(input.title().trim());
        // 참석자 ID 는 검증된 숫자 배열이라 직접 조립해도 JSON 주입 위험이 없다
        reservation.setAttendeeJson(attendeeIds.stream().map(String::valueOf).collect(Collectors.joining(",", "[", "]")));
        reservation.setMemoTxt(StringUtils.trimToNull(input.memo()));
        return reservation;
    }

    /** 참석자 ID 정리: null·본인 제외, 중복 제거, 본인 포함 20명 이내. */
    private List<Long> attendees(List<Long> ids, Long ownerId) {
        var unique = new LinkedHashSet<Long>(ids == null ? List.of() : ids);
        unique.remove(ownerId);
        unique.remove(null);
        if (unique.size() > MAX_ATTENDEES) {
            throw new BusinessException(MeetingErrorCode.ATTENDEE_INVALID);
        }
        return new ArrayList<>(unique);
    }

    /** 본인 소유·예약확정·지나지 않은 예약만 변경·취소할 수 있다. 남의 예약은 존재 여부를 숨기려고 NOT_FOUND 로 응답한다(IDOR 방지). */
    private void requireOwnUpcoming(Long reservationId, Long userId) {
        CamelHashMap row = mapper.selectOne(reservationId).orElseThrow(() -> new BusinessException(CommonErrorCode.NOT_FOUND));
        if (!userId.equals(row.getLong("userId"))) {
            throw new BusinessException(CommonErrorCode.NOT_FOUND);
        }
        if (!"RESERVED".equals(row.getString("statusCode")) || row.getLocalDate("rsvDate").isBefore(DateTimeUtils.today())) {
            throw new BusinessException(MeetingErrorCode.NOT_CANCELLABLE);
        }
    }

    private void syncInsert(MeetingReservation reservation, MeetingReservationRequest input, String loginId) {
        mapper.insertSchedule(reservation.getUserId(), reservation.getTitle(), reservation.getRsvDate(), time(reservation.getStartHm()),
                scheduleMemo(reservation, input), reservation.getRsvId(), loginId);
    }

    private String scheduleMemo(MeetingReservation reservation, MeetingReservationRequest input) {
        return "회의실 예약 " + time(reservation.getStartHm()) + "~" + time(reservation.getEndHm()) + " · 회의실 예약 화면에서 수정·취소";
    }

    private MeetingReservationResponse reload(Long reservationId, Long viewerId) {
        return mapper.selectOne(reservationId).map(row -> MeetingReservationResponse.from(row, viewerId))
                .orElseThrow(() -> new BusinessException(CommonErrorCode.INTERNAL_ERROR));
    }

    private CamelHashMap user() {
        return mapper.selectUser(currentUserProvider.getLoginId()).orElseThrow(() -> new BusinessException(CommonErrorCode.UNAUTHORIZED));
    }

    /** HH:mm → HHmm */
    private static String hm(String value) {
        return value.replace(":", "");
    }

    /** HHmm → HH:mm */
    private static String time(String hm) {
        return hm.substring(0, 2) + ":" + hm.substring(2);
    }

    private static boolean slotUnit(String hm) {
        return Integer.parseInt(hm.substring(2)) % SLOT_MINUTES == 0;
    }
}

/* ============================================================================
 * [코드 리뷰] 데이터 흐름: Controller → 로그인 사용자 확인 → 회의실 행 잠금 → 검증(날짜·운영 시간·수용 인원·참석자·겹침) → INSERT/UPDATE → 일정 연동 → 응답.
 * - 보안 관련: 본인 예약만 변경·취소(남의 예약은 404), 비고·참석자 ID 는 본인에게만 응답, SQL 은 #{} 바인딩만 사용 → SonarQube·ZAP 점검 대상.
 * - TODO:[개선안] 예약 알림(tb_ntcn_his)·미입실(NOSHOW) 배치·반복 예약은 후속. IP 는 현재 접근 정책 검증에 쓰지 않아 로그에도 남기지 않는다.
 *
 * [초보자 핵심 개념 2가지]
 * 1) 행 잠금(FOR UPDATE): 같은 회의실의 예약 검증·저장을 한 줄로 세워 두 사람이 동시에 같은 시간을 잡는 일을 막는다.
 * 2) 시간 겹침: 기존 [start, end) 와 새 [start, end) 가 겹치려면 기존.start < 새.end 이고 기존.end > 새.start 이어야 한다.
 * ============================================================================
 */
